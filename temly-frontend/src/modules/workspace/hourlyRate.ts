export const HOURLY_RATE_MAX = 999_999

export function isHourlyRateValid(raw: string): boolean {
  const value = raw.trim()
  if (!value) return true
  if (!/^\d{1,6}(?:[.,]\d{1,2})?$/.test(value)) return false
  return Number(value.replace(',', '.')) <= HOURLY_RATE_MAX
}
