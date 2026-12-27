<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import CreateWorkspaceDialog from './CreateWorkspaceDialog.vue'
import WorkspaceSwitcher from './WorkspaceSwitcher.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const timer = useTimerStore()
const isSwitching = ref(false)
const isCreateDialogOpen = ref(false)

const workspaces = computed(() => workspaceStore.sortedWorkspaces.map(workspace => ({
  id: workspace.id,
  title: workspace.isPersonal ? t('workspace.personal') : workspace.name,
  personal: workspace.isPersonal
})))

async function handleSwitchWorkspace(newId: number) {
  if (workspaceStore.activeWorkspaceId === newId || isSwitching.value) return

  isSwitching.value = true
  try {
    if (timer.isRunning) await timer.stop()
  } catch (error) {
    console.error('Ошибка при остановке таймера перед сменой пространства', error)
  } finally {
    workspaceStore.setActiveWorkspace(newId)
    window.location.reload()
  }
}
</script>

<template>
  <div class="workspace-selector px-2 py-1">
    <WorkspaceSwitcher
      :workspaces="workspaces"
      :active-id="workspaceStore.activeWorkspaceId ?? 0"
      :switching="isSwitching"
      @select="handleSwitchWorkspace"
      @create="isCreateDialogOpen = true"
    />
    <CreateWorkspaceDialog v-model="isCreateDialogOpen" />
  </div>
</template>
