export interface NamedPerson {
  userId: number
  userName: string
  email: string
}

// Подписи пользователей для отображения. Если имя повторяется, добавляем почту,
// чтобы разные люди не выглядели одинаково. Ключ всегда userId.
export function buildDisplayNames(people: NamedPerson[]): Map<number, string> {
  const counts = new Map<string, number>()
  people.forEach((p) => counts.set(p.userName, (counts.get(p.userName) ?? 0) + 1))

  return new Map(
    people.map((p) => [
      p.userId,
      (counts.get(p.userName) ?? 0) > 1 ? `${p.userName} (${p.email})` : p.userName
    ])
  )
}
