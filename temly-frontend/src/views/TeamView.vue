<script setup lang="ts">
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/api/client'
import { useWorkspaceStore } from '@/stores/workspace'
import type { WorkspaceMemberResponse } from '@/types/api'

const workspaceStore = useWorkspaceStore()

// Вычисляемые свойства для удобства в шаблоне
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const workspaceName = computed(() => workspaceStore.currentWorkspace?.name || '')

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
        <!-- В следующем шаге здесь появится таблица -->
        <p class="text-medium-emphasis">Загружено участников: {{ members?.length }}</p>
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
</style>