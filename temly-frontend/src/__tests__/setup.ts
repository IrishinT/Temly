// Фиксируем часовой пояс, чтобы тесты с датами одинаково работали на любой машине и в CI
process.env.TZ = 'UTC'

// В Node нет рабочего localStorage (на 24 его нет, на 25 он сломан без флага),
// а модуль i18n читает его при импорте. Подставляем простую заглушку только для тестов.
if (typeof globalThis.localStorage?.getItem !== 'function') {
  const store = new Map<string, string>()
  Object.defineProperty(globalThis, 'localStorage', {
    configurable: true,
    value: {
      getItem: (key: string) => store.get(key) ?? null,
      setItem: (key: string, value: string) => { store.set(key, String(value)) },
      removeItem: (key: string) => { store.delete(key) },
      clear: () => store.clear()
    }
  })
}
