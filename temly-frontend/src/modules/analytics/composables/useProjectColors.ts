const PROJECT_COLORS = [
  '#aa3bff', '#3b82f6', '#10b981', '#f59e0b', '#ec4899',
  '#06b6d4', '#ef4444', '#84cc16', '#8b5cf6', '#f97316'
]

const NO_PROJECT_COLOR = '#64748b'
const colorMap = new Map<number, string>()
let colorIndex = 0

export function useProjectColors() {
  function getProjectColor(projectId: number | null | undefined): string {
    if (!projectId) return NO_PROJECT_COLOR
    if (!colorMap.has(projectId)) {
      colorMap.set(projectId, PROJECT_COLORS[colorIndex % PROJECT_COLORS.length])
      colorIndex++
    }
    return colorMap.get(projectId)!
  }

  return { getProjectColor, PROJECT_COLORS, NO_PROJECT_COLOR }
}
