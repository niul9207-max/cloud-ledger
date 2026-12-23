import fs from 'node:fs'
import path from 'node:path'
import { DatabaseSync } from 'node:sqlite'

const dbPath = process.env.DB_PATH || path.resolve(process.cwd(), 'data', 'yunzhangben.db')
const outDir = process.env.BACKUP_DIR || path.resolve(process.cwd(), 'backups')
if (!fs.existsSync(dbPath)) {
  console.error('数据库不存在: ' + dbPath)
  process.exit(1)
}
fs.mkdirSync(outDir, { recursive: true })
const stamp = new Date().toISOString().replace(/[:.]/g, '-')
const outFile = path.join(outDir, 'yunzhangben-' + stamp + '.db')
const db = new DatabaseSync(dbPath)
try {
  db.exec("VACUUM INTO '" + outFile.replace(/'/g, "''") + "'")
  console.log('备份完成: ' + outFile)
} finally {
  db.close()
}
