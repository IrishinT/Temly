import dayjs from 'dayjs'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import type { TagResponse } from '@/modules/tags/types'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'

export const today = dayjs()
export const weekStart = today.startOf('week').startOf('day').toISOString()
export const weekEnd = today.endOf('week').endOf('day').toISOString()

export const demoTags: TagResponse[] = [
  { id: 1, name: 'аналитика', color: 'COLOR_03' },
  { id: 2, name: 'встреча', color: 'COLOR_05' },
  { id: 3, name: 'дизайн', color: 'COLOR_09' },
  { id: 4, name: 'менеджмент', color: 'COLOR_12' },
  { id: 5, name: 'обсуждение', color: 'COLOR_13' },
  { id: 6, name: 'поддержка', color: 'COLOR_14' },
  { id: 7, name: 'разработка', color: 'COLOR_01' }
]

export const demoClients: ClientResponse[] = [
  { id: 1, name: 'Внутренние задачи', color: 'COLOR_08', notes: 'Задачи команды', hourlyRate: null, isArchived: false, projects: [] },
  { id: 2, name: 'Гранд-Строй', color: 'COLOR_03', notes: null, hourlyRate: null, isArchived: false, projects: [] },
  { id: 3, name: 'Громова Анна (фотограф)', color: 'COLOR_06', notes: null, hourlyRate: null, isArchived: false, projects: [] },
  { id: 4, name: 'Архивный клиент', color: 'COLOR_04', notes: null, hourlyRate: null, isArchived: true, projects: [] }
]

export const demoProjects: ProjectResponse[] = [
  { id: 1, name: 'Администрирование', clientId: 1 },
  { id: 2, name: 'Обучение', clientId: 1 },
  { id: 3, name: 'Портфолио студии', clientId: 1 },
  { id: 4, name: 'Лендинг ЖК «Северный парк»', clientId: 2 },
  { id: 5, name: 'Презентация для инвесторов', clientId: 2 },
  { id: 6, name: 'Портфолио фотографа', clientId: 3 },
  { id: 7, name: 'Старый сайт', clientId: 2, isArchived: true }
].map(project => {
  const client = demoClients.find(item => item.id === project.clientId)
  return { ...project, clientName: client?.name ?? null, clientColor: client?.color ?? null, isArchived: project.isArchived ?? false }
})

export const demoMembers: WorkspaceMemberResponse[] = [
  { userId: 1, email: 'alex@example.invalid', userName: 'Алексей Смирнов', role: 'MEMBER', joinedAt: weekStart },
  { userId: 2, email: 'anna@example.invalid', userName: 'Анна Орлова', role: 'MANAGER', joinedAt: weekStart }
]
