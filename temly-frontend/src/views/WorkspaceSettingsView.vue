<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useMutation } from '@tanstack/vue-query'
import { api } from '@/api/client'
import { useWorkspaceStore } from '@/stores/workspace'
import { useNotificationStore } from '@/stores/notification'
import type { WorkspaceResponse, UpdateWorkspaceRequest } from '@/types/api'

const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const currentWorkspace = computed(() => workspaceStore.currentWorkspace)
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const canEdit = computed(() => workspaceStore.canManageWorkspace && !isPersonal.value)

// Локальное имя для редактирования
const workspaceName = ref(currentWorkspace.value?.name || '')

// Синхронизируем при загрузке или смене пространства
watch(
  () => currentWorkspace.value?.name,
  (name) => {
    if (name) workspaceName.value = name
  },
  { immediate: true }
)

const isNameChanged = computed(() => {
  return workspaceName.value.trim() !== (currentWorkspace.value?.name || '')
})

// Мутация переименования
const renameMutation = useMutation({
  mutationFn: (payload: UpdateWorkspaceRequest) =>
    api.put<WorkspaceResponse>(`/workspaces/${workspaceStore.activeWorkspaceId}`, payload),
  onSuccess: async () => {
    notify.success('Название пространства успешно обновлено')
    await workspaceStore.fetchWorkspaces()
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось обновить название')
  }
})

function handleSave() {
  if (!workspaceName.value.trim() || !canEdit.value || !isNameChanged.value) return
  renameMutation.mutate({ name: workspaceName.value.trim() })
}
</script>

<template>
  <div class="settings-view">
    <header class="mb-6">
      <h2>Настройки пространства: <span class="text-primary">{{ currentWorkspace?.name }}</span></h2>
    </header>

    <!-- Карточка 1: Основная информация и переименование -->
    <v-card class="bg-surface rounded-xl border pa-6 mb-6" elevation="0">
      <div class="d-flex align-center justify-space-between mb-4 flex-wrap ga-2">
        <h3 class="text-h6 font-weight-bold">Общая информация</h3>
        
        <div class="d-flex align-center ga-2">
          <!-- Тип пространства -->
          <v-chip size="small" variant="tonal" :color="isPersonal ? 'default' : 'primary'" class="font-weight-bold">
            {{ isPersonal ? 'Личное пространство' : 'Командное пространство' }}
          </v-chip>
          
          <!-- Роль текущего пользователя -->
          <v-chip size="small" variant="tonal" color="info" class="font-weight-bold text-uppercase">
            Ваша роль: {{ workspaceStore.currentRole }}
          </v-chip>
        </div>
      </div>

      <v-divider class="mb-5"></v-divider>

      <!-- Форма переименования -->
      <form @submit.prevent="handleSave" class="settings-form">
        <div class="input-group">
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            Название пространства
          </label>
          
          <div class="d-flex ga-3 align-center flex-wrap flex-sm-nowrap">
            <input
              v-model="workspaceName"
              type="text"
              class="custom-input"
              placeholder="Название организации"
              :disabled="!canEdit"
              required
            />

            <v-btn
              v-if="canEdit"
              type="submit"
              color="primary"
              variant="flat"
              class="text-none font-weight-bold px-5 rounded-lg action-btn"
              :loading="renameMutation.isPending.value"
              :disabled="!isNameChanged || !workspaceName.trim()"
            >
              Сохранить
            </v-btn>
          </div>
        </div>

        <!-- Поясняющие подсказки -->
        <p v-if="isPersonal" class="text-caption text-medium-emphasis mt-2 mb-0">
          <v-icon icon="mdi-information-outline" size="14" class="mr-1" />
          Личное пространство нельзя переименовать.
        </p>
        <p v-else-if="!workspaceStore.canManageWorkspace" class="text-caption text-medium-emphasis mt-2 mb-0">
          <v-icon icon="mdi-lock-outline" size="14" class="mr-1" />
          Только администраторы и владелец пространства могут изменять название.
        </p>
      </form>
    </v-card>
  </div>
</template>

<style scoped>
.settings-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.text-primary {
  color: var(--accent);
}

.bg-surface {
  background: var(--code-bg) !important;
}

.custom-input {
  width: 100%;
  max-width: 420px;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  transition: border-color 0.2s;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--accent);
}

.custom-input:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.action-btn {
  height: 42px !important;
}
</style>