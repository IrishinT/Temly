<script setup lang="ts">
import { ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useQueryClient } from '@tanstack/vue-query'
import { api } from '@/api/client'
import type { ProjectResponse } from '@/types/api'

const auth = useAuthStore()
const queryClient = useQueryClient()
const isRail = ref(false)

function prefetchProjects() {
  queryClient.prefetchQuery({
    queryKey: ['projects'],
    queryFn: async () => {
      const res = await api.get<ProjectResponse[]>('/projects')
      return res.data
    }
  })
}
</script>

<template>
  <v-navigation-drawer
    v-if="auth.isAuthenticated"
    :rail="isRail"
    permanent
    class="sidebar-drawer"
  >
    <!-- Шапка сайдбара (Логотип и кнопка сворачивания) -->
    <v-list-item class="px-2 py-3">
      <template v-slot:prepend>
        <v-btn
          :icon="isRail ? 'mdi-menu' : 'mdi-chevron-left'"
          variant="text"
          @click.stop="isRail = !isRail"
        ></v-btn>
      </template>
      <v-list-item-title class="text-h6 font-weight-bold ml-2">
        Temly
      </v-list-item-title>
    </v-list-item>

    <v-divider></v-divider>

    <!-- Основное меню -->
    <v-list density="compact" nav class="mt-2">
      <v-list-item
        to="/"
        prepend-icon="mdi-timer-outline"
        title="Таймер"
        color="primary"
      ></v-list-item>
      <v-list-item
        to="/projects"
        prepend-icon="mdi-folder-outline"
        title="Проекты"
        color="primary"
        @mouseenter="prefetchProjects"
      ></v-list-item>
    </v-list>

    <!-- Нижняя часть (Пользователь и выход) -->
    <template v-slot:append>
      <v-divider></v-divider>
      <v-list density="compact" nav>
        <v-list-item
          prepend-icon="mdi-account-outline"
          :title="auth.user?.email"
          class="text-medium-emphasis"
        ></v-list-item>
        <v-list-item
          prepend-icon="mdi-logout"
          title="Выйти"
          @click="auth.logout()"
          class="text-error"
        ></v-list-item>
      </v-list>
    </template>
  </v-navigation-drawer>
</template>

<style scoped>
.sidebar-drawer {
  background: var(--code-bg) !important;
  border-right: 1px solid var(--border) !important;
}

.text-error {
  color: #ef4444 !important;
}
</style>