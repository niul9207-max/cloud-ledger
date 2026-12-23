import test from 'node:test'
import assert from 'node:assert/strict'
import { openDb } from '../src/db.js'
import { createApp } from '../src/app.js'

async function startTestServer() {
  const db = openDb(':memory:')
  const app = createApp(db, { secret: 'test-secret', logRequests: false })
  const server = await new Promise(resolve => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s))
  })
  const base = 'http://127.0.0.1:' + server.address().port
  return {
    base,
    close: async () => {
      await new Promise(resolve => server.close(resolve))
      db.close()
    }
  }
}

async function json(res) {
  return { status: res.status, body: await res.json() }
}

test('登录：格式错误 / 密码错误 / 成功', async () => {
  const s = await startTestServer()
  try {
    let r = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'demo', password: '123' })
    }))
    assert.equal(r.status, 200)
    assert.equal(r.body.code, 1001)

    r = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'demo', password: '123456' })
    }))
    assert.equal(r.body.code, 0)
    assert.ok(r.body.data.token)
    assert.equal(r.body.data.userId, 'demo')
    assert.ok(r.body.data.expireAt > Date.now())

    // 已注册用户密码错误
    r = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'demo', password: 'wrongpw' })
    }))
    assert.equal(r.body.code, 1002)
  } finally {
    await s.close()
  }
})

test('鉴权：缺失或非法 token 返回 401', async () => {
  const s = await startTestServer()
  try {
    let r = await json(await fetch(s.base + '/bills'))
    assert.equal(r.status, 401)
    assert.equal(r.body.code, 401)

    r = await json(await fetch(s.base + '/bills', { headers: { authorization: 'Bearer bad.token' } }))
    assert.equal(r.status, 401)
  } finally {
    await s.close()
  }
})

test('账单：同一 opId 重复上传幂等，列表不重复', async () => {
  const s = await startTestServer()
  try {
    const login = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'alice', password: '123456' })
    }))
    const auth = { authorization: 'Bearer ' + login.body.data.token, 'content-type': 'application/json' }
    const dto = { opId: 'op-1', amount: 1234, categoryId: 1, date: '2026-12-02', note: '午餐', updateTime: 1000, deleted: false }

    const first = await json(await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify(dto) }))
    const second = await json(await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify(dto) }))
    assert.equal(first.body.code, 0)
    assert.equal(first.body.data.cloudId, second.body.data.cloudId)

    const other = await json(await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify({ ...dto, opId: 'op-2' }) }))
    assert.notEqual(first.body.data.cloudId, other.body.data.cloudId)

    const list = await json(await fetch(s.base + '/bills', { headers: auth }))
    assert.equal(list.body.code, 0)
    assert.equal(list.body.data.length, 2)
    assert.equal(list.body.data[0].amount, 1234)
  } finally {
    await s.close()
  }
})

test('账号隔离：用户只能看到自己的账单', async () => {
  const s = await startTestServer()
  try {
    async function loginAs(name) {
      const r = await json(await fetch(s.base + '/auth/login', {
        method: 'POST', headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ username: name, password: '123456' })
      }))
      return { authorization: 'Bearer ' + r.body.data.token, 'content-type': 'application/json' }
    }
    const a = await loginAs('user-a')
    const b = await loginAs('user-b')
    await fetch(s.base + '/bills', { method: 'POST', headers: a, body: JSON.stringify({ opId: 'x1', amount: 500, categoryId: 1, date: '2026-12-02', updateTime: 1000 }) })
    const listB = await json(await fetch(s.base + '/bills', { headers: b }))
    assert.equal(listB.body.data.length, 0)
    const listA = await json(await fetch(s.base + '/bills', { headers: a }))
    assert.equal(listA.body.data.length, 1)
  } finally {
    await s.close()
  }
})

test('墓碑：deleted=true 上传后列表标记为已删除，DELETE 幂等', async () => {
  const s = await startTestServer()
  try {
    const login = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'bob', password: '123456' })
    }))
    const auth = { authorization: 'Bearer ' + login.body.data.token, 'content-type': 'application/json' }
    const dto = { opId: 't1', amount: 999, categoryId: 2, date: '2026-12-02', updateTime: 1000 }
    const up = await json(await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify(dto) }))
    await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify({ ...dto, deleted: true, updateTime: 2000 }) })
    let list = await json(await fetch(s.base + '/bills', { headers: auth }))
    assert.equal(list.body.data[0].deleted, true)

    const del = await json(await fetch(s.base + '/bills/' + up.body.data.cloudId, { method: 'DELETE', headers: auth }))
    assert.equal(del.body.code, 0)
    const del2 = await json(await fetch(s.base + '/bills/' + up.body.data.cloudId, { method: 'DELETE', headers: auth }))
    assert.equal(del2.body.code, 0)
  } finally {
    await s.close()
  }
})

test('参数校验：非法金额返回业务码 4000', async () => {
  const s = await startTestServer()
  try {
    const login = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'carol', password: '123456' })
    }))
    const auth = { authorization: 'Bearer ' + login.body.data.token, 'content-type': 'application/json' }
    const r = await json(await fetch(s.base + '/bills', {
      method: 'POST', headers: auth,
      body: JSON.stringify({ opId: 'bad', amount: -1, categoryId: 1, date: '2026-12-02', updateTime: 1000 })
    }))
    assert.equal(r.body.code, 4000)
  } finally {
    await s.close()
  }
})
test('刷新 token 与修改密码', async () => {
  const s = await startTestServer()
  try {
    let r = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'dave', password: '123456' })
    }))
    const refreshToken = r.body.data.refreshToken
    const access = r.body.data.token

    // refresh 换新 access
    r = await json(await fetch(s.base + '/auth/refresh', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ refreshToken })
    }))
    assert.equal(r.body.code, 0)
    assert.ok(r.body.data.token)
    assert.notEqual(r.body.data.token, access)

    // 错误 refresh token -> 401
    r = await json(await fetch(s.base + '/auth/refresh', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ refreshToken: 'bad' })
    }))
    assert.equal(r.status, 401)

    const auth = { authorization: 'Bearer ' + access, 'content-type': 'application/json' }
    // 旧密码错误
    r = await json(await fetch(s.base + '/auth/password', {
      method: 'POST', headers: auth,
      body: JSON.stringify({ oldPassword: 'wrong1', newPassword: '654321' })
    }))
    assert.equal(r.body.code, 1002)
    // 修改成功
    r = await json(await fetch(s.base + '/auth/password', {
      method: 'POST', headers: auth,
      body: JSON.stringify({ oldPassword: '123456', newPassword: '654321' })
    }))
    assert.equal(r.body.code, 0)
    // 旧密码登录失败、新密码登录成功
    r = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'dave', password: '123456' })
    }))
    assert.equal(r.body.code, 1002)
    r = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'dave', password: '654321' })
    }))
    assert.equal(r.body.code, 0)
  } finally {
    await s.close()
  }
})

test('LWW：旧 updateTime 不覆盖新状态，较新的删除/撤销才生效', async () => {
  const s = await startTestServer()
  try {
    const login = await json(await fetch(s.base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'erin', password: '123456' })
    }))
    const auth = { authorization: 'Bearer ' + login.body.data.token, 'content-type': 'application/json' }
    const base = { opId: 'lww1', amount: 500, categoryId: 1, date: '2026-12-02' }

    await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify({ ...base, updateTime: 2000, deleted: false }) })
    // 旧时间戳的更新不生效
    await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify({ ...base, amount: 999, updateTime: 1000, deleted: false }) })
    let list = await json(await fetch(s.base + '/bills', { headers: auth }))
    assert.equal(list.body.data[0].amount, 500)

    // 较新的删除生效
    await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify({ ...base, updateTime: 3000, deleted: true }) })
    list = await json(await fetch(s.base + '/bills', { headers: auth }))
    assert.equal(list.body.data[0].deleted, true)

    // 较新的撤销删除（deleted=false）也能生效
    await fetch(s.base + '/bills', { method: 'POST', headers: auth, body: JSON.stringify({ ...base, updateTime: 4000, deleted: false }) })
    list = await json(await fetch(s.base + '/bills', { headers: auth }))
    assert.equal(list.body.data[0].deleted, false)
  } finally {
    await s.close()
  }
})

test('登录限流：超过阈值返回 429', async () => {
  const db = openDb(':memory:')
  const app = createApp(db, { secret: 'test-secret', rateMax: 2, rateWindowMs: 60000, logRequests: false })
  const server = await new Promise(resolve => { const s = app.listen(0, '127.0.0.1', () => resolve(s)) })
  const base = 'http://127.0.0.1:' + server.address().port
  try {
    for (let i = 0; i < 2; i++) {
      await fetch(base + '/auth/login', {
        method: 'POST', headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ username: 'frank', password: 'wrongpw' })
      })
    }
    const r = await json(await fetch(base + '/auth/login', {
      method: 'POST', headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ username: 'frank', password: 'wrongpw' })
    }))
    assert.equal(r.status, 429)
    assert.equal(r.body.code, 4290)
  } finally {
    await new Promise(resolve => server.close(resolve))
    db.close()
  }
})