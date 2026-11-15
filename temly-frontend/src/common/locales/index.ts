import { computed } from 'vue'
import { createI18n, type DefineLocaleMessage } from 'vue-i18n'
import dayjs from 'dayjs'
import { enUS } from 'date-fns/locale'
import type { Locale } from 'date-fns'

// Служебный блок meta в каждом языковом файле
interface LocaleMeta {
  label?: string
  flag?: string
  dateLocale?: Locale
}

// Автоматически находим и загружаем все .ts файлы в текущей папке (кроме index.ts)
const modules = import.meta.glob<{ default: DefineLocaleMessage }>('./*.ts', { eager: true })

const messages: Record<string, DefineLocaleMessage> = {}

for (const path in modules) {
  const match = path.match(/\/([a-zA-Z0-9_-]+)\.ts$/)
  if (match && match[1] !== 'index') {
    messages[match[1]] = modules[path].default || modules[path]
  }
}

export const DEFAULT_LOCALE = 'en'
export const availableLocales = Object.keys(messages)

function getMeta(code: string): LocaleMeta | undefined {
  return messages[code]?.meta as LocaleMeta | undefined
}

export const localeOptions = availableLocales.map(code => ({
  code,
  label: getMeta(code)?.label || code.toUpperCase(),
  flag: getMeta(code)?.flag || ''
}))

/**
 * Определение языка пользователя:
 * 1. Сохраненный в localStorage
 * 2. Полное совпадение navigator.language
 * 3. Базовый код языка (из 'ru-RU' берется 'ru')
 * 4. DEFAULT_LOCALE
 */
export function detectLocale(): string {
  const saved = localStorage.getItem('temly_locale')
  if (saved && messages[saved]) return saved

  const navLang = navigator.language?.toLowerCase() || ''
  if (messages[navLang]) return navLang

  const baseLang = navLang.split('-')[0]
  if (messages[baseLang]) return baseLang

  return DEFAULT_LOCALE
}

export const i18n = createI18n({
  legacy: false, // Обязательно false для Composition API
  locale: detectLocale(),
  fallbackLocale: DEFAULT_LOCALE,
  messages,
})

export const currentLocaleMeta = computed(() => {
  return localeOptions.find(l => l.code === i18n.global.locale.value) || localeOptions[0]
})

export const currentDateLocale = computed(() => {
  const currentLang = i18n.global.locale.value
  return getMeta(currentLang)?.dateLocale || enUS
})

/**
 * Ручное переключение языка (с сохранением выбора)
 */
export function setLocale(locale: string | null) {
  let newLocale: string
  if (locale && availableLocales.includes(locale)) {
    localStorage.setItem('temly_locale', locale)
    newLocale = locale
  } else {
    localStorage.removeItem('temly_locale')
    newLocale = detectLocale()
  }

  // Меняем язык в vue-i18n (UI обновится мгновенно)
  i18n.global.locale.value = newLocale

  // Перезагрузка все еще нужна для dayjs, так как его даты
  // внутри компонентов не отслеживают смену языка автоматически
  window.location.reload()
}

dayjs.locale(detectLocale())
