<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useTimerStore } from '@/modules/tracker/stores/timer'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const timer = useTimerStore()

const isSwitching = ref(false)
const isCreateDialogOpen = ref(false)
const newWorkspaceName = ref('')
const isCreating = ref(false)
const createError = ref('')

const activeWorkspaceName = computed(() => {
  const ws = workspaceStore.currentWorkspace
  if (!ws) return t('workspace.loading')
  return ws.isPersonal ? t('workspace.personal') : ws.name
})

async function handleSwitchWorkspace(newId: number) {
  if (workspaceStore.activeWorkspaceId === newId || isSwitching.value) return

  isSwitching.value = true

  try {
    if (timer.isRunning) {
      await timer.stop()
    }
  } catch (e) {
    console.error('Ошибка при остановке таймера перед сменой пространства', e)
  } finally {
    workspaceStore.setActiveWorkspace(newId)
    window.location.reload()
  }
}

async function handleCreateWorkspace() {
  if (!newWorkspaceName.value.trim()) return
  
  isCreating.value = true
  createError.value = ''
  
  try {
    await workspaceStore.createWorkspace(newWorkspaceName.value.trim())
    isCreateDialogOpen.value = false
    newWorkspaceName.value = ''
    window.location.reload()
  } catch (err: any) {
    createError.value = err.response?.data?.message || 'Не удалось создать пространство'
  } finally {
    isCreating.value = false
  }
}
</script>

<template>
  <div class="workspace-selector px-2 py-1">
    <!-- Кнопка-триггер меню -->
    <v-btn
      variant="flat"
      block
      class="workspace-trigger-btn justify-space-between text-none font-weight-medium rounded-lg px-3"
      :disabled="isSwitching"
    >
      <div class="d-flex align-center min-w-0 ga-2">
        <v-icon
          :icon="workspaceStore.isCurrentPersonal ? 'mdi-account' : 'mdi-domain'"
          size="18"
          color="var(--accent)"
        />
        <span class="text-truncate font-weight-bold workspace-name">
          {{ activeWorkspaceName }}
        </span>
      </div>

      <v-icon icon="mdi-chevron-down" size="16" class="ml-1 opacity-70 flex-shrink-0" />

      <!-- Выпадающее меню пространств -->
      <v-menu activator="parent" location="bottom start" offset="6">
        <v-card class="workspace-menu-card" elevation="4">
          <v-list density="compact" class="py-1">
            <v-list-subheader class="text-caption text-uppercase font-weight-bold">
              Ваши пространства
            </v-list-subheader>
            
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
              <v-list-item-title>
                {{ ws.isPersonal ? t('workspace.personal') : ws.name }}
              </v-list-item-title>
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
    </v-btn>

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
  </div>
</template>

<style scoped>
.workspace-trigger-btn {
  background: rgba(255, 255, 255, 0.035) !important;
  border: 1px solid var(--border);
  height: 40px !important;
  color: var(--text-h);
  transition: all 0.2s ease;
}

.workspace-trigger-btn:hover {
  background: rgba(255, 255, 255, 0.07) !important;
  border-color: rgba(255, 255, 255, 0.15);
}

.workspace-name {
  color: var(--text-h);
  font-size: 0.9rem;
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

.text-error {
  color: #ef4444 !important;
}

.min-w-0 {
  min-width: 0;
}
</style>