import { DatabaseSync } from 'node:sqlite'
import fs from 'node:fs'
import path from 'node:path'

export function openDb(dbPath) {
  if (dbPath !== ':memory:') {
    fs.mkdirSync(path.dirname(dbPath), { recursive: true })
  }
  const db = new DatabaseSync(dbPath)
  db.exec('PRAGMA journal_mode = WAL;')
  db.exec('PRAGMA foreign_keys = ON;')
  db.exec(
    'CREATE TABLE IF NOT EXISTS users (' +
    '  username TEXT PRIMARY KEY,' +
    '  password_hash TEXT NOT NULL,' +
    '  created_at INTEGER NOT NULL' +
    ');' +
    'CREATE TABLE IF NOT EXISTS bills (' +
    '  cloud_id TEXT PRIMARY KEY,' +
    '  op_id TEXT NOT NULL,' +
    '  user_id TEXT NOT NULL,' +
    '  amount INTEGER NOT NULL,' +
    '  category_id INTEGER NOT NULL,' +
    '  date TEXT NOT NULL,' +
    '  note TEXT NOT NULL DEFAULT \'\',' +
    '  update_time INTEGER NOT NULL,' +
    '  deleted INTEGER NOT NULL DEFAULT 0,' +
    '  UNIQUE(user_id, op_id)' +
    ');' +
    'CREATE INDEX IF NOT EXISTS idx_bills_user_time ON bills(user_id, update_time);'
  )
  return db
}
