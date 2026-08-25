import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { useWorkspaceStore } from '@/stores/workspace'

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
  
  // Добавляем заголовок везде, кроме роутов аутентификации и самих воркспейсов
  if (workspaceStore.activeWorkspaceId && !url.startsWith('/auth') && !url.startsWith('/workspaces')) {
    config.headers['X-Workspace-Id'] = workspaceStore.activeWorkspaceId.toString()
  }

  config.headers['Accept-Language'] = navigator.language || 'ru'

  return config
})

// Если токен протух (401), сбрасываем авторизацию
api.interceptors.response.use(
  (res) => res,
  (error) => {
    const authStore = useAuthStore()
    const notify = useNotificationStore()

    if (error.response?.status === 401) {
      authStore.logout()
    }

    if (error.response?.data?.code === 'NOT_A_WORKSPACE_MEMBER') {
      const workspaceStore = useWorkspaceStore()
      workspaceStore.fetchWorkspaces() // Перезапрашиваем список (стор сам выберет доступный)
      notify.error('Доступ к пространству ограничен. Выполнен переход в другое пространство.')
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