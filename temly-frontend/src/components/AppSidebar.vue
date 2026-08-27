<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useWorkspaceStore, getWorkspaceDisplayName } from '@/stores/workspace'
import { useTimerStore } from '@/stores/timer'
import { useQueryClient } from '@tanstack/vue-query'
import { api } from '@/api/client'
import { t } from '@/locales'
import type { ProjectResponse } from '@/types/api'

const auth = useAuthStore()
const workspaceStore = useWorkspaceStore()
const timer = useTimerStore()
const queryClient = useQueryClient()

const isRail = ref(false)
const isSwitching = ref(false)

const isCreateDialogOpen = ref(false)
const newWorkspaceName = ref('')
const isCreating = ref(false)
const createError = ref('')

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
  return workspaceStore.currentWorkspaceDisplayName || t('workspace.loading')
})

async function handleCreateWorkspace() {
  if (!newWorkspaceName.value.trim()) return
  
  isCreating.value = true
  createError.value = ''
  
  try {
    await workspaceStore.createWorkspace(newWorkspaceName.value.trim())
    isCreateDialogOpen.value = false
    newWorkspaceName.value = ''
    window.location.reload() // Мягкая перезагрузка для сброса стейта старого воркспейса
  } catch (err: any) {
    createError.value = err.response?.data?.message || 'Не удалось создать пространство'
  } finally {
    isCreating.value = false
  }
}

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
            
            <!-- Итерируемся по sortedWorkspaces -->
            <v-list-item
              v-for="ws in workspaceStore.sortedWorkspaces"
              :key="ws.id"
              :value="ws.id"
              :active="ws.id === workspaceStore.activeWorkspaceId"
              color="primary"
              @click="handleSwitchWorkspace(ws.id)"
            >
              <template v-slot:prepend>
                <v-icon :icon="ws.isPersonal ? 'mdi-account' : 'mdi-domain'" size="20" class="mr-3 opacity-70" />
              </template>
              <!-- Выводим локализованное название -->
              <v-list-item-title>{{ getWorkspaceDisplayName(ws) }}</v-list-item-title>
            </v-list-item>

            <v-divider class="my-1"></v-divider>
            
            <div class="px-2 pb-2 pt-1">
              <v-btn
                block
                variant="tonal"
                color="primary"
                prepend-icon="mdi-plus"
                class="text-none font-weight-bold rounded-lg"
                @click="isCreateDialogOpen = true"
              >
                Новое пространство
              </v-btn>
            </div>
          </v-list>
        </v-card>
      </v-menu>
    </v-list-item>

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

    <!-- Диалог создания пространства -->
    <v-dialog v-model="isCreateDialogOpen" max-width="400">
      <v-card class="bg-surface rounded-xl border">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          Новое пространство
        </v-card-title>
        <v-card-text class="px-5 pt-3 pb-2">
          <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
            Название компании или команды
          </label>
          <input
            v-model="newWorkspaceName"
            type="text"
            placeholder="Например: My awesome agency"
            class="dialog-input"
            @input="createError = ''"
            @keyup.enter="handleCreateWorkspace"
            autofocus
          />
          <div v-if="createError" class="text-error text-caption mt-1">{{ createError }}</div>
        </v-card-text>
        <v-card-actions class="px-5 pb-5 pt-2">
          <v-spacer></v-spacer>
          <v-btn 
            variant="text" 
            class="text-none"
            @click="isCreateDialogOpen = false" 
            :disabled="isCreating"
          >
            Отмена
          </v-btn>
          <v-btn
            color="primary"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            :loading="isCreating"
            :disabled="!newWorkspaceName.trim()"
            @click="handleCreateWorkspace"
          >
            Создать
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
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

.dialog-input {
  width: 100%;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  transition: border-color 0.2s;
  font-size: 0.95rem;
}

.dialog-input:focus {
  border-color: var(--accent);
}

</style>