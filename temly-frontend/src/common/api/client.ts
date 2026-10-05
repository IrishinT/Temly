import axios from 'axios'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import { i18n } from '@/common/locales'

export const api = axios.create({
  baseURL: '/api/v1',
  headers: {
    'Content-Type': 'application/json'
  }
})

// Автоматически подставляем JWT токен, Workspace ID и текущий язык интерфейса
api.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  if (authStore.token) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }

  const workspaceStore = useWorkspaceStore()
  const url = config.url || ''
  
  if (workspaceStore.activeWorkspaceId && !url.startsWith('/auth') && !url.startsWith('/workspaces')) {
    config.headers['X-Workspace-Id'] = workspaceStore.activeWorkspaceId.toString()
  }

  // Передаем текущий язык приложения (с учетом системного автоопределения или ручного выбора)
  const currentLocale = (i18n.global.locale as any).value || 'ru'
  config.headers['Accept-Language'] = currentLocale

  return config
})

// Обработка ошибок ответов согласно Error Contract
api.interceptors.response.use(
  (res) => res,
  (error) => {
    const notify = useNotificationStore()
    const t = i18n.global.t

    // 1. Сервер недоступен или отсутствует сеть
    if (!error.response) {
      notify.error(t('common.errors.network'))
      return Promise.reject(error)
    }

    const status = error.response.status
    const data = error.response.data || {}
    const errorCode = data.code
    const serverMessage = data.message

    // 2. Обработка 401 Unauthorized
    // При BAD_CREDENTIALS (неверный пароль) форму обрабатывает LoginView локально — разлогин не нужен
    if (status === 401 && errorCode !== 'BAD_CREDENTIALS') {
      const authStore = useAuthStore()
      authStore.logout()
    }

    // 3. Пользователь исключен из пространства или пространство удалено
    if (errorCode === 'NOT_A_WORKSPACE_MEMBER' || errorCode === 'WORKSPACE_NOT_FOUND') {
      const workspaceStore = useWorkspaceStore()
      workspaceStore.fetchWorkspaces()
      notify.error(serverMessage || t('common.errors.workspaceRestricted'))
      return Promise.reject(error)
    }

    // 4. Ограничение прав (403 ACCESS_DENIED)
    if (status === 403 && errorCode === 'ACCESS_DENIED') {
      notify.error(serverMessage || t('common.errors.accessDenied'))
      return Promise.reject(error)
    }

    // 5. Попытка трекинга в архивный проект или клиента
    if (errorCode === 'PROJECT_ARCHIVED' || errorCode === 'CLIENT_ARCHIVED') {
      notify.error(serverMessage || t('common.errors.projectArchived'))
      return Promise.reject(error)
    }

    // 6. Ошибки 500 (внутренний сбой сервера)
    if (status >= 500) {
      notify.error(serverMessage || t('common.errors.server'))
      return Promise.reject(error)
    }

    return Promise.reject(error)
  }
)