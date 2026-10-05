import axios from 'axios'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'

export const api = axios.create({
  baseURL: '/api/v1',
  headers: {
    'Content-Type': 'application/json'
  }
})

// Автоматически подставляем JWT токен в заголовок Authorization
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

  config.headers['Accept-Language'] = navigator.language || 'ru'

  return config
})

// Обработка ошибок ответов
api.interceptors.response.use(
  (res) => res,
  (error) => {
    const authStore = useAuthStore()
    const notify = useNotificationStore()

    if (error.response?.status === 401) {
      authStore.logout()
    }

    const errorCode = error.response?.data?.code

    if (errorCode === 'NOT_A_WORKSPACE_MEMBER' || errorCode === 'WORKSPACE_NOT_FOUND') {
      const workspaceStore = useWorkspaceStore()
      workspaceStore.fetchWorkspaces()
      notify.error('Доступ к пространству ограничен. Выполнен переход в другое пространство.')
    }

    if (error.response?.status === 403 && errorCode === 'ACCESS_DENIED') {
      notify.error(error.response?.data?.message || 'У вас недостаточно прав для выполнения этого действия.')
    }

    // Перехват попытки работы с архивным проектом
    if (errorCode === 'PROJECT_ARCHIVED') {
      notify.error(error.response?.data?.message || 'Проект или клиент находится в архиве. Выберите активный проект.')
      return Promise.reject(error)
    }

    if (!error.response) {
      notify.error('Сервер недоступен. Проверьте подключение к сети.')
      return Promise.reject(error)
    }

    if (error.response.status >= 500) {
      notify.error('Произошла внутренняя ошибка сервера. Попробуйте позже.')
      return Promise.reject(error)
    }

    return Promise.reject(error)
  }
)