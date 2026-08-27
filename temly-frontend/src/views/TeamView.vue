<script setup lang="ts">
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/api/client'
import { useWorkspaceStore } from '@/stores/workspace'
import { useAuthStore } from '@/stores/auth'
import dayjs from 'dayjs'
import type { WorkspaceMemberResponse } from '@/types/api'

const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()

// Вычисляемые свойства для удобства в шаблоне
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const workspaceName = computed(() => workspaceStore.currentWorkspace?.name || '')

function formatDate(iso: string) {
  return dayjs(iso).format('D MMMM YYYY')
}

function getRoleColor(role: string) {
  if (role === 'OWNER') return 'primary'
  if (role === 'ADMIN') return 'info'
  return 'default'
}

function getInitials(email: string) {
  return email.substring(0, 2).toUpperCase()
}

// Загрузка участников (только для не-персональных пространств)
const { data: members, isLoading, isError } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: !isPersonal.value // В Personal-режиме API вернёт ошибку, поэтому отключаем запрос
})
</script>

<template>
  <div class="team-view">
    <header class="d-flex align-center justify-space-between mb-6">
      <h2>Команда пространства: <span class="text-primary">{{ workspaceName }}</span></h2>
    </header>

    <!-- Заглушка для личного пространства -->
    <v-card 
      v-if="isPersonal" 
      class="pa-10 text-center rounded-xl team-placeholder-card" 
      elevation="0"
    >
      <v-icon icon="mdi-account-group-outline" size="64" class="text-medium-emphasis mb-4" />
      <h3 class="text-h5 font-weight-bold mb-2">Это ваше личное пространство</h3>
      <p class="text-medium-emphasis mb-0 max-w-md mx-auto" style="max-width: 400px;">
        В персональное пространство нельзя приглашать участников. Чтобы работать над проектами совместно с коллегами, создайте командное пространство в меню слева.
      </p>
    </v-card>

    <!-- Основной контент для командного пространства -->
    <div v-else>
      <div v-if="isLoading" class="d-flex align-center justify-center pa-10 text-medium-emphasis">
        <v-progress-circular indeterminate size="24" class="mr-3" color="primary"></v-progress-circular>
        <span>Загрузка участников...</span>
      </div>
      
      <v-alert
        v-else-if="isError"
        type="error"
        variant="tonal"
        class="rounded-lg"
      >
        Не удалось загрузить список участников.
      </v-alert>

    <div v-else class="members-content">
        <v-card variant="flat" class="border rounded-xl bg-surface overflow-hidden">
          <v-table class="bg-transparent members-table">
            <thead>
              <tr>
                <th class="text-left font-weight-bold">Пользователь</th>
                <th class="text-left font-weight-bold">Роль</th>
                <th class="text-left font-weight-bold">Дата подключения</th>
                <th class="text-right font-weight-bold"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="member in members" :key="member.userId">
                <td class="py-3">
                  <div class="d-flex align-center ga-3">
                    <v-avatar color="var(--accent-bg)" size="36">
                      <span class="text-primary font-weight-bold text-caption">{{ getInitials(member.email) }}</span>
                    </v-avatar>
                    <span class="font-weight-medium">{{ member.email }}</span>
                    <v-chip
                      v-if="member.userId === authStore.user?.id"
                      size="x-small"
                      color="primary"
                      variant="tonal"
                      class="ml-2 font-weight-bold"
                    >
                      Вы
                    </v-chip>
                  </div>
                </td>
                <td>
                  <v-chip
                    :color="getRoleColor(member.role)"
                    size="small"
                    variant="tonal"
                    class="font-weight-bold text-uppercase"
                  >
                    {{ member.role }}
                  </v-chip>
                </td>
                <td class="text-medium-emphasis">
                  {{ formatDate(member.joinedAt) }}
                </td>
                <td class="text-right">
                  <!-- Заглушка для меню действий (Добавим на шаге 3.4) -->
                  <v-btn icon="mdi-dots-vertical" variant="text" size="small" color="var(--text)" disabled />
                </td>
              </tr>
            </tbody>
          </v-table>
        </v-card>
      </div>
    </div>
  </div>
</template>

<style scoped>
.team-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.text-primary {
  color: var(--accent);
}

.team-placeholder-card {
  background: var(--code-bg) !important;
  border: 1px dashed var(--border) !important;
}

.bg-surface {
  background: var(--code-bg) !important;
}

.members-table th {
  color: var(--text) !important;
  font-size: 0.85rem !important;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  border-bottom: 1px solid var(--border) !important;
}

.members-table td {
  border-bottom: 1px solid var(--border) !important;
  color: var(--text-h);
}

.members-table tr:last-child td {
  border-bottom: none !important;
}

</style>