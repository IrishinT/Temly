import type { JournalDemoEvent, WorkspaceLimitItem, WorkspaceSwitcherOption } from './workspaceUiKitTypes'

export const workspaceSwitcherDemoOptions: WorkspaceSwitcherOption[] = [
  { id: 1, title: 'Личное пространство', personal: true },
  { id: 2, title: 'Дизайн-студия «Лаванда»', personal: false },
  { id: 3, title: 'Команда разработки', personal: false }
]
export const workspaceCreationDemoId = 3

export const workspaceSettingsDemoValues = {
  workspaceName: 'Дизайн-студия «Лаванда»',
  companyName: 'ООО «Лаванда»',
  taxId: '7701234567',
  hourlyRate: 3500,
  currency: 'RUB'
}
export const workspaceSettingsDemoTaxIdError = 'Некорректная контрольная сумма ИНН.'
export const workspaceLimitDemoOverallUsage = 80
export const workspaceInvitationDemo = {
  workspaceName: 'Дизайн-студия «Лаванда»',
  maskedInviteEmail: 'm•••@example.invalid',
  accountEmail: 'alex@example.invalid',
  invitationText: 'Анна Орлова приглашает вас присоединиться к пространству.'
}

export const workspaceLimitDemoItems: WorkspaceLimitItem[] = [
  { label: 'Клиенты', item: { used: 6, limit: 10 } },
  { label: 'Проекты', item: { used: 9, limit: 10 } },
  { label: 'Теги', item: { used: 10, limit: 10 } },
  { label: 'Участники', item: { used: 2, limit: -1 } }
]

export const workspaceJournalActors = [
  { title: 'Все авторы', value: null },
  { title: 'Алексей Смирнов', value: 1 },
  { title: 'Анна Орлова', value: 2 }
]

export const workspaceJournalGroups = [
  { title: 'Все события', value: null },
  { title: 'Записи времени', value: 'timeEntries' },
  { title: 'Проекты', value: 'projects' },
  { title: 'Клиенты', value: 'clients' },
  { title: 'Участники', value: 'members' },
  { title: 'Настройки пространства', value: 'settings' }
]

export const workspaceJournalEventTitles: Record<string, string> = {
  MEMBER_ROLE_CHANGED: 'Изменена роль участника',
  PROJECT_CREATED: 'Создан проект',
  TIME_ENTRY_DELETED: 'Удалена запись времени',
  CLIENT_CREATED: 'Создан клиент',
  MEMBER_ADDED: 'Добавлен участник',
  WORKSPACE_SETTINGS_CHANGED: 'Изменены настройки пространства'
}

export const workspaceJournalDemoEvents: JournalDemoEvent[] = [
  { id: 1, eventType: 'MEMBER_ROLE_CHANGED', group: 'members', icon: 'mdi-account-cog-outline', subject: 'Анна Орлова', actor: 'Алексей Смирнов', actorId: 1, date: 'Сегодня, 14:32', details: [], changes: [{ field: 'Роль', from: 'Участник', to: 'Менеджер' }] },
  { id: 2, eventType: 'PROJECT_CREATED', group: 'projects', icon: 'mdi-folder-outline', subject: 'Лендинг ЖК «Северный парк»', actor: 'Анна Орлова', actorId: 2, date: 'Сегодня, 11:08', details: [{ icon: 'mdi-domain', label: 'Клиент', text: 'Гранд-Строй' }] },
  { id: 3, eventType: 'TIME_ENTRY_DELETED', group: 'timeEntries', icon: 'mdi-timer-outline', subject: 'Подготовка макетов', actor: 'Алексей Смирнов', actorId: 1, date: 'Вчера, 18:47', details: [{ icon: 'mdi-folder-outline', label: 'Проект', text: 'Лендинг ЖК «Северный парк»' }, { icon: 'mdi-tag-outline', label: 'Тег', text: 'Дизайн' }, { icon: 'mdi-clock-outline', label: 'Длительность', text: '00:42:18' }] },
  { id: 4, eventType: 'CLIENT_CREATED', group: 'clients', icon: 'mdi-domain', subject: 'Гранд-Строй', actor: 'Алексей Смирнов', actorId: 1, date: '24 дек. 2026, 16:20', details: [] },
  { id: 5, eventType: 'MEMBER_ADDED', group: 'members', icon: 'mdi-account-plus-outline', subject: 'Ирина Волкова', actor: 'Анна Орлова', actorId: 2, date: '23 дек. 2026, 10:05', details: [{ icon: 'mdi-account-outline', label: 'Роль', text: 'Участник' }] },
  { id: 6, eventType: 'WORKSPACE_SETTINGS_CHANGED', group: 'settings', icon: 'mdi-cog-outline', actor: 'Алексей Смирнов', actorId: 1, date: '22 дек. 2026, 09:14', details: [], changes: [{ field: 'Валюта', from: '₽ RUB', to: '$ USD' }] }
]
