import crypto from 'node:crypto'

export function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex')
  const hash = crypto.scryptSync(password, salt, 32).toString('hex')
  return salt + ':' + hash
}

export function verifyPassword(password, stored) {
  const parts = String(stored || '').split(':')
  if (parts.length !== 2) return false
  const expected = Buffer.from(parts[1], 'hex')
  const actual = crypto.scryptSync(password, parts[0], 32)
  return expected.length === actual.length && crypto.timingSafeEqual(expected, actual)
}

export function signToken(payload, secret) {
  const body = Buffer.from(JSON.stringify(payload)).toString('base64url')
  const sig = crypto.createHmac('sha256', secret).update(body).digest('base64url')
  return body + '.' + sig
}

export function verifyToken(token, secret) {
  if (!token) return null
  const pieces = String(token).split('.')
  if (pieces.length !== 2) return null
  const body = pieces[0]
  const sig = pieces[1]
  const expected = crypto.createHmac('sha256', secret).update(body).digest('base64url')
  const a = Buffer.from(sig)
  const b = Buffer.from(expected)
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null
  try {
    const payload = JSON.parse(Buffer.from(body, 'base64url').toString('utf8'))
    if (!payload.exp || payload.exp <= Date.now()) return null
    return payload
  } catch {
    return null
  }
}

export function cloudIdFor(userId, opId) {
  return 'c_' + crypto.createHash('sha256').update(userId + '|' + opId).digest('hex').slice(0, 24)
}
