// Флаги стран (SVG из пакета flag-icons, как у переключателя языка) и знаки валют.
// Эмодзи не используем: их не во всех шрифтах рисуют одинаково
import flagRU from 'flag-icons/flags/4x3/ru.svg'
import flagBY from 'flag-icons/flags/4x3/by.svg'
import flagKZ from 'flag-icons/flags/4x3/kz.svg'
import flagUA from 'flag-icons/flags/4x3/ua.svg'
import flagUS from 'flag-icons/flags/4x3/us.svg'
import flagDE from 'flag-icons/flags/4x3/de.svg'
import flagGB from 'flag-icons/flags/4x3/gb.svg'

// Список должен совпадать с enum CompanyCountry на бэкенде
export const COUNTRY_FLAGS: Record<string, string> = {
  RU: flagRU,
  BY: flagBY,
  KZ: flagKZ,
  UA: flagUA,
  US: flagUS,
  DE: flagDE,
  GB: flagGB
}

// Список должен совпадать с допустимыми валютами пространства
export const CURRENCY_OPTIONS: { code: string; symbol: string }[] = [
  { code: 'RUB', symbol: '₽' },
  { code: 'USD', symbol: '$' },
  { code: 'EUR', symbol: '€' },
  { code: 'KZT', symbol: '₸' },
  { code: 'BYN', symbol: 'Br' }
]

const offsetFormatters = new Map<string, Intl.DateTimeFormat>()

// Подпись часового пояса с текущим смещением, например «Europe/Moscow (GMT+3)».
// Значение в API остаётся IANA-идентификатором: смещение меняется с переходом на летнее время
export function timeZoneTitle(zone: string): string {
  let formatter = offsetFormatters.get(zone)
  if (!formatter) {
    formatter = new Intl.DateTimeFormat('en-US', { timeZone: zone, timeZoneName: 'shortOffset' })
    offsetFormatters.set(zone, formatter)
  }
  const offset = formatter.formatToParts(new Date()).find((p) => p.type === 'timeZoneName')?.value ?? ''
  return `${zone} (${offset})`
}
