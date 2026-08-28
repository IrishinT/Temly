<script setup lang="ts">
import { ref, watch } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { ProjectResponse } from '@/modules/projects/types'
import WorkspaceSelector from '@/modules/workspace/components/WorkspaceSelector.vue'

const auth = useAuthStore()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()

const isRail = ref(false)

watch(
  () => auth.isAuthenticated,
  async (isAuth) => {
    if (isAuth) {
      await workspaceStore.fetchWorkspaces()
    }
  },
  { immediate: true }
)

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
    <div v-if="isRail" class="d-flex justify-center py-2">
      <v-btn
        icon="mdi-menu"
        variant="text"
        @click="isRail = false"
      ></v-btn>
    </div>

    <!-- В развернутом состоянии: логотип, кнопка сворачивания и меню пространств -->
    <div v-else class="sidebar-header pb-2">
      <div class="d-flex align-center justify-space-between px-3 py-2">
        <span class="text-h6 font-weight-bold">Temly</span>
        <v-btn
          icon="mdi-chevron-left"
          variant="text"
          size="small"
          @click="isRail = true"
        ></v-btn>
      </div>

      <!-- Вынесенный селектор пространства -->
      <WorkspaceSelector />
    </div>

    <v-divider></v-divider>

    <!-- Основное меню -->
    <v-list density="compact" nav class="mt-2">
      <!-- Секция Трекинг -->
      <v-list-subheader v-show="!isRail" class="text-caption font-weight-bold">ТРЕКИНГ</v-list-subheader>
      <v-list-item
        to="/"
        prepend-icon="mdi-timer-outline"
        title="Таймер"
        color="primary"
      ></v-list-item>

      <!-- Секция Пространство -->
      <v-list-subheader v-show="!isRail" class="text-caption font-weight-bold mt-2">ПРОСТРАНСТВО</v-list-subheader>
      <v-list-item
        to="/projects"
        prepend-icon="mdi-folder-outline"
        title="Проекты"
        color="primary"
        @mouseenter="prefetchProjects"
      ></v-list-item>
      
      <v-list-item
        to="/workspace/team"
        prepend-icon="mdi-account-group-outline"
        title="Команда"
        color="primary"
      ></v-list-item>

      <v-list-item
        to="/workspace/settings"
        prepend-icon="mdi-cog-outline"
        title="Настройки"
        color="primary"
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