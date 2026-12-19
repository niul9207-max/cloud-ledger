import path from 'node:path'
import crypto from 'node:crypto'
import { openDb } from './db.js'
import { createApp } from './app.js'

const port = Number(process.env.PORT || 3000)
const dbPath = process.env.DB_PATH || path.resolve(process.cwd(), 'data', 'yunzhangben.db')

let secret = process.env.TOKEN_SECRET
if (!secret) {
  secret = 'dev-secret-change-me'
  console.warn('[warn] TOKEN_SECRET 未设置，正在使用开发默认值；上线前必须配置环境变量')
}

const db = openDb(dbPath)
const app = createApp(db, { secret })

const server = app.listen(port, '0.0.0.0', () => {
  console.log('[yunzhangben-server] listening on http://0.0.0.0:' + port)
  console.log('[yunzhangben-server] db = ' + dbPath)
  console.log('[yunzhangben-server] emulator base url = http://10.0.2.2:' + port + '/')
})

function shutdown() {
  server.close(() => {
    try { db.close() } catch {}
    process.exit(0)
  })
}
process.on('SIGINT', shutdown)
process.on('SIGTERM', shutdown)
