import axios, { type AxiosRequestConfig } from 'axios'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import { i18n } from '@/common/locales'
import { getApiErrorStatus } from '@/common/api/errors'
import router from '@/router'

export const api = axios.create({
  baseURL: '/api/v1',
  withCredentials: true,
  // Без таймаута зависший запрос висит бесконечно, а при refresh блокирует очередь запросов
  timeout: 30000,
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

  const isClientInvitationEndpoint =
    url.startsWith('/invitations/preview') ||
    url.startsWith('/invitations/accept') ||
    url.startsWith('/invitations/decline')

  if (workspaceStore.activeWorkspaceId && config.headers['X-Workspace-Id'] == null && !url.startsWith('/auth') && !url.startsWith('/workspaces') && !isClientInvitationEndpoint) {
    config.headers['X-Workspace-Id'] = workspaceStore.activeWorkspaceId.toString()
  }

  const currentLocale = i18n.global.locale.value || 'ru'
  config.headers['Accept-Language'] = currentLocale

  return config
})

interface PendingRequest {
  resolve: (token: string) => void
  reject: (error: unknown) => void
}

let isRefreshing = false
let failedQueue: PendingRequest[] = []

function processQueue(error: unknown, token: string | null = null) {
  failedQueue.forEach((prom) => {
    if (error) {
      prom.reject(error)
    } else if (token) {
      prom.resolve(token)
    }
  })
  failedQueue = []
}

// Обработка ошибок ответов согласно Error Contract
api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const notify = useNotificationStore()
    const t = i18n.global.t
    const originalRequest = error.config as AxiosRequestConfig & { _retry?: boolean }

    // 1. Нет связи с сервером
    if (!error.response) {
      notify.error(t('common.errors.network'))
      return Promise.reject(error)
    }

    const status = error.response.status
    const data = error.response.data || {}
    const errorCode = data.code
    const url = originalRequest.url || ''

    // Нормализация ошибки валидации полей
    if (errorCode === 'VALIDATION_FAILED' && data.validationErrors && typeof data.validationErrors === 'object') {
      const firstError = Object.values(data.validationErrors)[0]
      if (typeof firstError === 'string' && firstError.trim()) {
        data.message = firstError
      }
    }

    // Лимит nginx по IP приходит без JSON: подставляем локализованное сообщение,
    // чтобы формы показали его так же, как сообщение backend
    if (status === 429 && !data.message) {
      error.response.data = { message: t('common.errors.tooManyRequests') }
    }

    const serverMessage = data.message

    // 2. Механизм Silent Refresh при 401 Unauthorized
    const isAuthEndpoint =
      url.includes('/auth/login') ||
      url.includes('/auth/refresh') ||
      url.includes('/auth/register') ||
      url.includes('/auth/logout') ||
      url.includes('/auth/verify-email')

    if (status === 401 && !originalRequest._retry && !isAuthEndpoint) {
      if (isRefreshing) {
        return new Promise<string>((resolve, reject) => {
          failedQueue.push({ resolve, reject })
        })
          .then((newToken) => {
            if (originalRequest.headers) {
              originalRequest.headers.Authorization = `Bearer ${newToken}`
            }
            return api(originalRequest)
          })
          .catch((err) => Promise.reject(err))
      }

      originalRequest._retry = true
      isRefreshing = true

      try {
        const { data: refreshData } = await api.post<{ token: string }>('/auth/refresh', undefined, { timeout: 15000 })
        const authStore = useAuthStore()
        authStore.setAccessToken(refreshData.token)

        processQueue(null, refreshData.token)

        if (originalRequest.headers) {
          originalRequest.headers.Authorization = `Bearer ${refreshData.token}`
        }
        return api(originalRequest)
      } catch (refreshErr: unknown) {
        processQueue(refreshErr, null)
        // Сессию сбрасываем, только если сервер отказал; обрыв связи или таймаут не должны разлогинивать
        const refreshStatus = getApiErrorStatus(refreshErr)
        if (refreshStatus !== undefined && [400, 401, 403].includes(refreshStatus)) {
          const authStore = useAuthStore()
          authStore.clearSession()
          router.push('/login')
        }
        return Promise.reject(refreshErr)
      } finally {
        isRefreshing = false
      }
    }

    // 3. Пользователь исключен из пространства или пространство удалено
    if (errorCode === 'NOT_A_WORKSPACE_MEMBER' || errorCode === 'WORKSPACE_NOT_FOUND') {
      const workspaceStore = useWorkspaceStore()
      workspaceStore.fetchWorkspaces()
      notify.error(serverMessage || t('common.errors.workspaceRestricted'))
      return Promise.reject(error)
    }

    // 4. Ограничение прав (403 ACCESS_DENIED) — USER_NOT_VERIFIED пропускаем, он обрабатывается в LoginView
    if (status === 403 && errorCode === 'ACCESS_DENIED') {
      notify.error(serverMessage || t('common.errors.accessDenied'))
      return Promise.reject(error)
    }

    // 5. Архивные сущности
    if (errorCode === 'PROJECT_ARCHIVED' || errorCode === 'CLIENT_ARCHIVED') {
      notify.error(serverMessage || t('common.errors.projectArchived'))
      return Promise.reject(error)
    }

    // 6. Ошибки 500
    if (status >= 500) {
      notify.error(serverMessage || t('common.errors.server'))
      return Promise.reject(error)
    }

    return Promise.reject(error)
  }
)
