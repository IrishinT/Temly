<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import CreateWorkspaceDialog from './CreateWorkspaceDialog.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const timer = useTimerStore()

const isSwitching = ref(false)
const isCreateDialogOpen = ref(false)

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
</script>

<template>
  <div class="workspace-selector px-2 py-1">
    <v-btn
      variant="flat"
      block
      class="workspace-trigger-btn justify-space-between text-none font-weight-medium rounded-lg px-3"
      :disabled="isSwitching"
    >
      <div class="d-flex align-center min-w-0 ga-2 workspace-label">
        <v-icon
          :icon="workspaceStore.isCurrentPersonal ? 'mdi-account' : 'mdi-domain'"
          size="18"
          color="var(--ui-kit-primary)"
          class="flex-shrink-0"
        />
        <span class="text-truncate font-weight-bold workspace-name">
          {{ activeWorkspaceName }}
        </span>
      </div>

      <v-icon icon="mdi-chevron-down" size="16" class="ml-1 opacity-70 flex-shrink-0" />

      <v-menu activator="parent" location="bottom start" offset="6">
        <v-card class="workspace-menu-card" elevation="4">
          <v-list density="compact" class="py-1">
            <v-list-subheader class="text-caption text-uppercase font-weight-bold">
              {{ t('workspace.yourWorkspaces') }}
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
                {{ t('workspace.newWorkspace') }}
              </v-btn>
            </div>
          </v-list>
        </v-card>
      </v-menu>
    </v-btn>

    <CreateWorkspaceDialog v-model="isCreateDialogOpen" />
  </div>
</template>

<style scoped>
.workspace-trigger-btn {
  background: rgba(255, 255, 255, 0.035) !important;
  border: 1px solid var(--ui-kit-border);
  height: 40px !important;
  color: var(--ui-kit-text-primary);
  transition: all 0.2s ease;
  overflow: hidden;
  max-width: 100%;
}

/* Контент кнопки должен занимать ширину и сжиматься, иначе длинное имя растягивает кнопку */
.workspace-trigger-btn :deep(.v-btn__content) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  min-width: 0;
}

.workspace-trigger-btn:hover {
  background: rgba(255, 255, 255, 0.07) !important;
  border-color: rgba(255, 255, 255, 0.15);
}

.workspace-label {
  flex: 1 1 0;
  min-width: 0;
  overflow: hidden;
}

.workspace-name {
  color: var(--ui-kit-text-primary);
  font-size: 0.9rem;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workspace-menu-card {
  background: var(--ui-kit-surface);
  border: 1px solid var(--ui-kit-border);
  border-radius: 8px;
  min-width: 220px;
}

.min-w-0 {
  min-width: 0;
}
</style>
