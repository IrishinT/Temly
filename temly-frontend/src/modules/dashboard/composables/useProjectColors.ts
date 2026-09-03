// Яркие цвета, хорошо читаемые на темном фоне (Vuetify surface)
const PROJECT_COLORS = [
  '#aa3bff', // Наш акцентный фиолетовый
  '#3b82f6', // Синий
  '#10b981', // Изумрудный
  '#f59e0b', // Янтарный
  '#ec4899', // Розовый
  '#06b6d4', // Циан
  '#ef4444', // Красный
  '#84cc16', // Лаймовый
  '#8b5cf6', // Фиолетовый
  '#f97316'  // Оранжевый
]

const NO_PROJECT_COLOR = '#64748b' // Нейтральный slate-500 для записей "Без проекта"

// Сохраняем цвета за проектами в рамках сессии
const colorMap = new Map<number, string>()
let colorIndex = 0

export function useProjectColors() {
  function getProjectColor(projectId: number | null | undefined): string {
    if (!projectId) return NO_PROJECT_COLOR
    
    // Если проекту еще не назначен цвет — берем следующий по кругу
    if (!colorMap.has(projectId)) {
      colorMap.set(projectId, PROJECT_COLORS[colorIndex % PROJECT_COLORS.length])
      colorIndex++
    }
    
    return colorMap.get(projectId)!
  }

  return { getProjectColor, PROJECT_COLORS, NO_PROJECT_COLOR }
}