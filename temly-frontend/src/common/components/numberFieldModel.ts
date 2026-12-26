export function clampNumber(value: number, min: number, max: number | undefined, step: number) {
  const maximum = max ?? Number.POSITIVE_INFINITY
  const bounded = Math.max(min, Math.min(maximum, value))
  const stepped = min + Math.round((bounded - min) / step) * step
  return Number(stepped.toFixed(12))
}

export function isNumberPasteAllowed(value: string, allowDecimal: boolean, allowNegative: boolean) {
  const sign = allowNegative ? '-?' : ''
  const decimals = allowDecimal ? '(?:[.,]\\d+)?' : ''
  return new RegExp(`^${sign}\\d+${decimals}$`).test(value.trim())
}
