import express from 'express'
import { hashPassword, verifyPassword, signToken, verifyToken, cloudIdFor } from './auth.js'

const DATE_RE = /^\d{4}-\d{2}-\d{2}$/

export function createApp(db, options = {}) {
  const secret = options.secret || 'dev-secret-change-me'
  const tokenTtlMs = options.tokenTtlMs || 7 * 24 * 3600 * 1000
  const refreshTtlMs = options.refreshTtlMs || 30 * 24 * 3600 * 1000
  const rateWindowMs = options.rateWindowMs || 60 * 1000
  const rateMax = options.rateMax || 10
  const logRequests = options.logRequests !== false

  const app = express()
  app.disable('x-powered-by')
  app.use(express.json({ limit: '1mb' }))

  if (logRequests) {
    app.use((req, res, next) => {
      const started = Date.now()
      res.on('finish', () => {
        console.log('[req] ' + req.method + ' ' + req.path + ' -> ' + res.statusCode + ' (' + (Date.now() - started) + 'ms)')
      })
      next()
    })
  }

  const ok = (res, data = null) => res.json({ code: 0, message: 'ok', data })
  const fail = (res, code, message, status = 200) => res.status(status).json({ code, message })

  const findUser = db.prepare('SELECT username, password_hash FROM users WHERE username = ?')
  const insertUser = db.prepare('INSERT INTO users (username, password_hash, created_at) VALUES (?, ?, ?)')
  const updatePassword = db.prepare('UPDATE users SET password_hash = ? WHERE username = ?')
  const listBills = db.prepare(
    'SELECT cloud_id, op_id, amount, category_id, date, note, update_time, deleted ' +
    'FROM bills WHERE user_id = ? AND update_time >= ? ORDER BY update_time ASC'
  )
  // LWW：只有 update_time 不早于现有记录才覆盖，避免旧请求把新状态冲掉（含撤销删除）
  const upsertBill = db.prepare(
    'INSERT INTO bills (cloud_id, op_id, user_id, amount, category_id, date, note, update_time, deleted) ' +
    'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ' +
    'ON CONFLICT(user_id, op_id) DO UPDATE SET ' +
    'amount = excluded.amount, category_id = excluded.category_id, date = excluded.date, ' +
    'note = excluded.note, update_time = excluded.update_time, deleted = excluded.deleted ' +
    'WHERE excluded.update_time >= bills.update_time'
  )
  const deleteBill = db.prepare(
    'UPDATE bills SET deleted = 1, update_time = ? WHERE cloud_id = ? AND user_id = ?'
  )

  // 登录限流：按 IP + 账号记录尝试时间（单机内存滑动窗口）
  const loginAttempts = new Map()
  function rateLimited(key) {
    const now = Date.now()
    const list = (loginAttempts.get(key) || []).filter(t => now - t < rateWindowMs)
    if (list.length >= rateMax) {
      loginAttempts.set(key, list)
      return true
    }
    list.push(now)
    loginAttempts.set(key, list)
    if (loginAttempts.size > 5000) loginAttempts.clear()
    return false
  }

  function issueSession(username) {
    const now = Date.now()
    const access = signToken({ sub: username, typ: 'access', exp: now + tokenTtlMs }, secret)
    const refresh = signToken({ sub: username, typ: 'refresh', exp: now + refreshTtlMs }, secret)
    return { token: access, refreshToken: refresh, userId: username, expireAt: now + tokenTtlMs }
  }

  function authRequired(req, res, next) {
    const header = req.headers.authorization || ''
    const token = header.startsWith('Bearer ') ? header.slice(7).trim() : ''
    const payload = verifyToken(token, secret)
    if (!payload || payload.typ !== 'access') {
      return fail(res, 401, '登录已过期', 401)
    }
    req.userId = payload.sub
    next()
  }

  app.get('/health', (req, res) => {
    res.json({ ok: true, time: Date.now() })
  })

  app.post('/auth/login', (req, res) => {
    const body = req.body || {}
    const username = String(body.username || '').trim()
    const password = String(body.password || '')
    if (username.length < 1 || username.length > 32 || password.length < 6 || password.length > 64) {
      return fail(res, 1001, '账号或密码格式不正确')
    }

    const key = (req.ip || '') + '|' + username
    if (rateLimited(key)) {
      return fail(res, 4290, '尝试过于频繁，请 1 分钟后再试', 429)
    }

    const existing = findUser.get(username)
    if (existing) {
      if (!verifyPassword(password, existing.password_hash)) {
        return fail(res, 1002, '账号或密码错误')
      }
    } else {
      insertUser.run(username, hashPassword(password), Date.now())
    }
    ok(res, issueSession(username))
  })

  app.post('/auth/refresh', (req, res) => {
    const body = req.body || {}
    const payload = verifyToken(String(body.refreshToken || ''), secret)
    if (!payload || payload.typ !== 'refresh') {
      return fail(res, 401, '登录已过期', 401)
    }
    if (!findUser.get(payload.sub)) {
      return fail(res, 401, '登录已过期', 401)
    }
    ok(res, issueSession(payload.sub))
  })

  app.post('/auth/password', authRequired, (req, res) => {
    const body = req.body || {}
    const oldPassword = String(body.oldPassword || '')
    const newPassword = String(body.newPassword || '')
    if (newPassword.length < 6 || newPassword.length > 64) {
      return fail(res, 1001, '新密码长度需为 6–64 位')
    }
    const user = findUser.get(req.userId)
    if (!user || !verifyPassword(oldPassword, user.password_hash)) {
      return fail(res, 1002, '原密码不正确')
    }
    updatePassword.run(hashPassword(newPassword), req.userId)
    ok(res, null)
  })

  app.get('/bills', authRequired, (req, res) => {
    const since = Number(req.query.since || 0)
    const rows = listBills.all(req.userId, Number.isFinite(since) ? since : 0)
    ok(res, rows.map(row => ({
      cloudId: row.cloud_id,
      opId: row.op_id,
      amount: row.amount,
      categoryId: row.category_id,
      date: row.date,
      note: row.note,
      updateTime: row.update_time,
      deleted: !!row.deleted
    })))
  })

  app.post('/bills', authRequired, (req, res) => {
    const b = req.body || {}
    const opId = String(b.opId || '')
    const amount = Number(b.amount)
    const categoryId = Number(b.categoryId)
    const date = String(b.date || '')
    const updateTime = Number(b.updateTime)
    if (!opId || opId.length > 64 || !Number.isInteger(amount) || amount < 0 ||
        !Number.isInteger(categoryId) || !DATE_RE.test(date) ||
        !Number.isFinite(updateTime) || updateTime <= 0) {
      return fail(res, 4000, '参数不合法')
    }
    const cloudId = cloudIdFor(req.userId, opId)
    upsertBill.run(
      cloudId, opId, req.userId, amount, categoryId, date,
      String(b.note || '').slice(0, 200), Math.trunc(updateTime), b.deleted ? 1 : 0
    )
    ok(res, { cloudId, opId })
  })

  app.delete('/bills/:cloudId', authRequired, (req, res) => {
    deleteBill.run(Date.now(), String(req.params.cloudId || ''), req.userId)
    ok(res, null)
  })

  app.use((req, res) => fail(res, 404, '接口不存在', 404))

  app.use((err, req, res, next) => {
    if (err && err.type === 'entity.parse.failed') {
      return fail(res, 400, '请求体不是合法 JSON', 400)
    }
    console.error('[error]', err)
    fail(res, 500, '服务器内部错误', 500)
  })

  return app
}
