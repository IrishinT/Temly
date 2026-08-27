<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useWorkspaceStore } from '@/stores/workspace'
import { useTimerStore } from '@/stores/timer'
import { useQueryClient } from '@tanstack/vue-query'
import { api } from '@/api/client'
import type { ProjectResponse } from '@/types/api'

const auth = useAuthStore()
const workspaceStore = useWorkspaceStore()
const timer = useTimerStore()
const queryClient = useQueryClient()

const isRail = ref(false)
const isSwitching = ref(false)

watch(
  () => auth.isAuthenticated,
  async (isAuth) => {
    if (isAuth) {
      await workspaceStore.fetchWorkspaces()
    }
  },
  { immediate: true }
)

const activeWorkspaceName = computed(() => {
  const ws = workspaceStore.workspaces.find((w) => w.id === workspaceStore.activeWorkspaceId)
  return ws ? ws.name : 'Загрузка...'
})

async function handleSwitchWorkspace(newId: number) {
  if (workspaceStore.activeWorkspaceId === newId || isSwitching.value) return

  isSwitching.value = true

  try {
    // Принудительно останавливаем таймер в ТЕКУЩЕМ пространстве
    if (timer.isRunning) {
      await timer.stop()
    }
  } catch (e) {
    console.error('Ошибка при остановке таймера перед сменой пространства', e)
  } finally {
    // Меняем ID пространства
    workspaceStore.setActiveWorkspace(newId)
    // Жестко перезагружаем страницу (самый надежный способ сбросить всё состояние)
    window.location.reload()
  }
}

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
<!-- В свернутом состоянии: просто кнопка по центру -->
    <div v-if="isRail" class="d-flex justify-center py-2">
      <v-btn
        icon="mdi-menu"
        variant="text"
        @click="isRail = false"
      ></v-btn>
    </div>

    <!-- В развернутом состоянии: логотип, кнопка сворачивания и меню пространств -->
    <v-list-item v-else class="px-2 py-3 cursor-pointer" :disabled="isSwitching">
      <template v-slot:prepend>
        <v-btn
          icon="mdi-chevron-left"
          variant="text"
          @click.stop="isRail = true"
        ></v-btn>
      </template>

      <!-- Название приложения -->
      <v-list-item-title class="text-h6 font-weight-bold ml-2">
        Temly
      </v-list-item-title>

      <!-- Название пространства -->
      <v-list-item-subtitle class="ml-2 mt-1 d-flex align-center font-weight-medium" style="color: var(--accent);">
        <span class="text-truncate">{{ activeWorkspaceName }}</span>
        <v-icon icon="mdi-chevron-down" size="14" class="ml-1 opacity-70" />
      </v-list-item-subtitle>

      <!-- Меню пространств -->
      <v-menu activator="parent" location="bottom start" offset="8">
        <v-card class="workspace-menu-card" elevation="4">
          <v-list density="compact" class="py-1">
            <v-list-subheader class="text-caption text-uppercase font-weight-bold">Ваши пространства</v-list-subheader>
            
            <v-list-item
              v-for="ws in workspaceStore.workspaces"
              :key="ws.id"
              :value="ws.id"
              :active="ws.id === workspaceStore.activeWorkspaceId"
              color="primary"
              @click="handleSwitchWorkspace(ws.id)"
            >
              <template v-slot:prepend>
                <v-icon :icon="ws.isPersonal ? 'mdi-account' : 'mdi-domain'" size="20" class="mr-3 opacity-70" />
              </template>
              <v-list-item-title>{{ ws.name }}</v-list-item-title>
            </v-list-item>
          </v-list>
        </v-card>
      </v-menu>
    </v-list-item>

    <v-divider></v-divider>

    <!-- Основное меню -->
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

.workspace-menu-card {
  background: var(--card-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
  min-width: 220px;
}
</style>