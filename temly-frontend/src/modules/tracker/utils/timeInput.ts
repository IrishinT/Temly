import dayjs from 'dayjs'

export interface TimeParts {
  h: string
  m: string
}

export function isoToTimeParts(iso: string | null | undefined): TimeParts {
  if (!iso) return { h: '', m: '' }
  const d = dayjs(iso)
  return { h: d.format('HH'), m: d.format('mm') }
}

export function clampDigits(value: string, max: number): string {
  return value.replace(/\D/g, '').slice(0, max)
}

export function isValidTimeParts(h: string, m: string): boolean {
  if (h.length !== 2 || m.length !== 2) return false
  const hh = Number(h)
  const mm = Number(m)
  return hh >= 0 && hh <= 23 && mm >= 0 && mm <= 59
}

export function buildIsoFromParts(baseDateIso: string, h: string, m: string): string {
  const baseDate = dayjs(baseDateIso).format('YYYY-MM-DD')
  return dayjs(baseDate)
    .hour(Number(h))
    .minute(Number(m))
    .second(0)
    .millisecond(0)
    .toISOString()
}

export function resolveEndIso(startIso: string, endH: string, endM: string): string {
  const baseDate = dayjs(startIso).format('YYYY-MM-DD')
  let end = dayjs(baseDate).hour(Number(endH)).minute(Number(endM)).second(0).millisecond(0)
  const start = dayjs(startIso)

  if (!end.isAfter(start)) {
    end = end.add(1, 'day')
  }

  return end.toISOString()
}

export function calcDurationSeconds(startIso: string, endIso: string): number {
  return Math.max(0, Math.floor((dayjs(endIso).valueOf() - dayjs(startIso).valueOf()) / 1000))
}
