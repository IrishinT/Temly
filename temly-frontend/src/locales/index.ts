import { ref } from 'vue'

// Автоматически находим и загружаем все .ts файлы в текущей папке (кроме index.ts)
const modules = import.meta.glob<{ default: Record<string, any> }>('./*.ts', { eager: true })

const messages: Record<string, Record<string, any>> = {}

for (const path in modules) {
  const match = path.match(/\/([a-zA-Z0-9_-]+)\.ts$/)
  if (match && match[1] !== 'index') {
    messages[match[1]] = modules[path].default || modules[path]
  }
}

export const DEFAULT_LOCALE = 'en'
export const availableLocales = Object.keys(messages)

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

export const currentLocale = ref<string>(detectLocale())

/**
 * Ручное переключение языка (с сохранением выбора)
 */
export function setLocale(locale: string) {
  if (messages[locale]) {
    currentLocale.value = locale
    localStorage.setItem('temly_locale', locale)
  }
}

/**
 * Получение перевода с поддержкой fallback на DEFAULT_LOCALE
 */
export function t(path: string): string {
  const resolvePath = (loc: string): string | undefined => {
    const keys = path.split('.')
    let current: any = messages[loc]

    for (const key of keys) {
      if (current && typeof current === 'object' && key in current) {
        current = current[key]
      } else {
        return undefined
      }
    }
    return typeof current === 'string' ? current : undefined
  }

  // 1. Ищем в текущем языке -> 2. В дефолтном языке -> 3. Возвращаем ключ
  return resolvePath(currentLocale.value) ?? resolvePath(DEFAULT_LOCALE) ?? path
}