export function clampNumber(value: number, min: number, max: number | undefined, step: number) {
  const maximum = max ?? Number.POSITIVE_INFINITY
  const bounded = Math.max(min, Math.min(maximum, value))
  const stepped = min + Math.round((bounded - min) / step) * step
  return Number(stepped.toFixed(12))
}

export function isNumberInputAllowed(
  value: string,
  options: { allowDecimal: boolean; allowNegative: boolean; max?: number; maxIntegerDigits?: number; precision?: number }
) {
  if (!value) return true
  const sign = options.allowNegative ? '-?' : ''
  const integer = options.maxIntegerDigits === undefined ? '\\d*' : `\\d{0,${options.maxIntegerDigits}}`
  const allowsDecimal = options.allowDecimal && options.precision !== 0
  const decimals = allowsDecimal
    ? `(?:[.,]\\d{0,${options.precision ?? ''}})?`
    : ''
  const pattern = new RegExp(`^${sign}${integer}${decimals}$`)
  if (!pattern.test(value)) return false
  const normalized = value.replace(',', '.')
  if (!/\d/.test(normalized) || /[.-]$/.test(normalized)) return true
  const number = Number(normalized)
  return Number.isFinite(number) && (options.max === undefined || number <= options.max)
}
