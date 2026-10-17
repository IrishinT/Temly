// Правила повторяют бэкенд (models/user/validation). Меняем их вместе.

const PERSON_NAME_RE = /^[\p{L}\p{M}][\p{L}\p{M} .'’-]*$/u
const STRICT_EMAIL_RE = /^[a-z0-9](?:[a-z0-9._%+-]{0,62}[a-z0-9])?@(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$/

export const PASSWORD_MIN_CHARS = 8
export const PASSWORD_MAX_CHARS = 40
// BCrypt использует только первые 72 байта пароля
export const PASSWORD_MAX_BYTES = 72

// Пробелы по краям убираются, внутренние схлопываются в один
export function normalizePersonName(value: string): string {
  return value.trim().replace(/\s+/g, ' ')
}

export function isValidPersonName(value: string): boolean {
  const name = normalizePersonName(value)
  return name.length >= 2 && name.length <= 100 && PERSON_NAME_RE.test(name)
}

export function isValidStrictEmail(value: string): boolean {
  const email = value.trim().toLowerCase()
  return email.length <= 254 && STRICT_EMAIL_RE.test(email)
}

export type PasswordLengthIssue = 'short' | 'long'

export function passwordLengthIssue(value: string): PasswordLengthIssue | null {
  if (value.length < PASSWORD_MIN_CHARS) return 'short'
  const chars = [...value].length
  const bytes = new TextEncoder().encode(value).length
  if (chars > PASSWORD_MAX_CHARS || bytes > PASSWORD_MAX_BYTES) return 'long'
  return null
}
