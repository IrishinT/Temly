import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/common/api/client'
import type { AuthResponse, UserProfileResponse } from '@/modules/auth/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(null)
  const user = ref<UserProfileResponse | null>(null)
  const isAppInitialized = ref(false)

  const isAuthenticated = computed(() => !!token.value)

  const fullName = computed(() => {
    if (!user.value) return ''
    const parts = [user.value.firstName, user.value.lastName].filter(Boolean)
    return parts.length > 0 ? parts.join(' ') : user.value.email
  })

  const initials = computed(() => {
    if (!user.value) return '?'
    const { firstName, lastName, email } = user.value
    if (firstName && lastName) {
      return `${firstName[0]}${lastName[0]}`.toUpperCase()
    }
    if (firstName) {
      return firstName.slice(0, 2).toUpperCase()
    }
    return email ? email.slice(0, 2).toUpperCase() : '?'
  })

  function setAccessToken(newToken: string) {
    token.value = newToken
  }

  function saveAuth(data: AuthResponse) {
    token.value = data.token
    
    const workspaceStore = useWorkspaceStore()
    if (data.defaultWorkspaceId && !workspaceStore.activeWorkspaceId) {
      workspaceStore.setActiveWorkspace(data.defaultWorkspaceId)
    }
  }

  async function fetchUser() {
    if (!token.value) return
    try {
      const res = await api.get<UserProfileResponse>('/auth/me')
      user.value = res.data
    } catch {
      clearSession()
    }
  }

  async function initSession(): Promise<boolean> {
    try {
      const res = await api.post<AuthResponse>('/auth/refresh')
      saveAuth(res.data)
      await fetchUser()
      return true
    } catch {
      clearSession()
      return false
    } finally {
      isAppInitialized.value = true
    }
  }

  async function logout() {
    try {
      await api.post('/auth/logout')
    } catch {
      // Игнорируем сетевые ошибки при логауте
    } finally {
      clearSession()
      useWorkspaceStore().clear()
      window.location.href = '/login'
    }
  }

  function clearSession() {
    token.value = null
    user.value = null
  }

  return {
    token,
    user,
    isAppInitialized,
    isAuthenticated,
    fullName,
    initials,
    setAccessToken,
    saveAuth,
    fetchUser,
    initSession,
    logout,
    clearSession
  }
})