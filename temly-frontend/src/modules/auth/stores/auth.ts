import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/common/api/client'
import type { AuthResponse, UserProfileResponse } from '@/modules/auth/types'
import router from '@/router/index'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('temly_jwt'))
  const user = ref<UserProfileResponse | null>(null)

  const isAuthenticated = computed(() => !!token.value)

  function saveAuth(data: AuthResponse) {
    token.value = data.token
    localStorage.setItem('temly_jwt', data.token)
    user.value = { id: data.userId, email: data.email }

        if (data.defaultWorkspaceId) {
      useWorkspaceStore().setActiveWorkspace(data.defaultWorkspaceId)
    }
  }

  async function fetchUser() {
    if (!token.value) return
    try {
      const res = await api.get<UserProfileResponse>('/auth/me')
      user.value = res.data
    } catch {
      logout()
    }
  }

  function logout() {
    token.value = null
    user.value = null
    localStorage.removeItem('temly_jwt')
    useWorkspaceStore().clear()
    
    router.push('/login')
  }

  return { token, user, isAuthenticated, saveAuth, fetchUser, logout }
})