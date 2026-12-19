import express from 'express'
import { hashPassword, verifyPassword, signToken, verifyToken, cloudIdFor } from './auth.js'

const DATE_RE = /^\d{4}-\d{2}-\d{2}$/

export function createApp(db, options = {}) {
  const secret = options.secret || 'dev-secret-change-me'
  const tokenTtlMs = options.tokenTtlMs || 7 * 24 * 3600 * 1000

  const app = express()
  app.disable('x-powered-by')
  app.use(express.json({ limit: '1mb' }))

  const ok = (res, data = null) => res.json({ code: 0, message: 'ok', data })
  const fail = (res, code, message, status = 200) => res.status(status).json({ code, message })

  const findUser = db.prepare('SELECT username, password_hash FROM users WHERE username = ?')
  const insertUser = db.prepare('INSERT INTO users (username, password_hash, created_at) VALUES (?, ?, ?)')
  const listBills = db.prepare(
    'SELECT cloud_id, op_id, amount, category_id, date, note, update_time, deleted ' +
    'FROM bills WHERE user_id = ? AND update_time >= ? ORDER BY update_time ASC'
  )
  const upsertBill = db.prepare(
    'INSERT INTO bills (cloud_id, op_id, user_id, amount, category_id, date, note, update_time, deleted) ' +
    'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ' +
    'ON CONFLICT(user_id, op_id) DO UPDATE SET ' +
    'amount = excluded.amount, category_id = excluded.category_id, date = excluded.date, ' +
    'note = excluded.note, update_time = excluded.update_time, ' +
    'deleted = MAX(bills.deleted, excluded.deleted)'
  )
  const deleteBill = db.prepare(
    'UPDATE bills SET deleted = 1, update_time = ? WHERE cloud_id = ? AND user_id = ?'
  )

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

    const existing = findUser.get(username)
    if (existing) {
      if (!verifyPassword(password, existing.password_hash)) {
        return fail(res, 1002, '账号或密码错误')
      }
    } else {
      insertUser.run(username, hashPassword(password), Date.now())
    }

    const now = Date.now()
    const access = signToken({ sub: username, typ: 'access', exp: now + tokenTtlMs }, secret)
    const refresh = signToken({ sub: username, typ: 'refresh', exp: now + 30 * 24 * 3600 * 1000 }, secret)
    ok(res, { token: access, refreshToken: refresh, userId: username, expireAt: now + tokenTtlMs })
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
