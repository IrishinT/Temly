<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useMutation } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import type { WorkspaceResponse, UpdateWorkspaceRequest } from '@/modules/workspace/types'

const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const currentWorkspace = computed(() => workspaceStore.currentWorkspace)
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const canEdit = computed(() => workspaceStore.canManageWorkspace && !isPersonal.value)

// Локальное имя для редактирования
const workspaceName = ref(currentWorkspace.value?.name || '')
const isLeaveDialogOpen = ref(false)
const isDeleteDialogOpen = ref(false)
const deleteConfirmName = ref('')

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

const leaveMutation = useMutation({
  mutationFn: () => api.delete(`/members/${authStore.user?.id}`),
  onSuccess: async () => {
    notify.success('Вы вышли из пространства')
    isLeaveDialogOpen.value = false
    
    // Переключаемся на Personal-пространство
    const personal = workspaceStore.workspaces.find((w) => w.isPersonal)
    if (personal) {
      workspaceStore.setActiveWorkspace(personal.id)
    }
    window.location.href = '/'
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось покинуть пространство')
  }
})

const deleteWorkspaceMutation = useMutation({
  mutationFn: () => api.delete(`/workspaces/${workspaceStore.activeWorkspaceId}`),
  onSuccess: async () => {
    notify.success('Пространство безвозвратно удалено')
    isDeleteDialogOpen.value = false
    
    // Переключаемся на Personal-пространство
    const personal = workspaceStore.workspaces.find((w) => w.isPersonal)
    if (personal) {
      workspaceStore.setActiveWorkspace(personal.id)
    }
    window.location.href = '/'
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось удалить пространство')
  }
})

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
    <!-- Карточка 2: Опасная зона (скрыта для Personal-пространства) -->
    <v-card v-if="!isPersonal" class="bg-surface rounded-xl border danger-zone-card pa-6" elevation="0">
      <h3 class="text-h6 font-weight-bold text-error mb-2 d-flex align-center ga-2">
        <v-icon icon="mdi-alert-octagon-outline" size="22" color="error" />
        Опасная зона
      </h3>
      <p class="text-caption text-medium-emphasis mb-4">
        Действия в этом блоке могут привести к потере доступа к данным организации.
      </p>

      <v-divider class="mb-5"></v-divider>

      <!-- Вариант 1: Владелец (Удаление организации) -->
      <div v-if="workspaceStore.isOwner" class="d-flex align-center justify-space-between flex-wrap ga-4">
        <div>
          <div class="font-weight-bold text-body-1">Удалить это пространство</div>
          <div class="text-caption text-medium-emphasis">
            Все проекты, таймеры и данные участников будут безвозвратно удалены.
          </div>
        </div>

        <v-btn
          color="error"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg"
          @click="isDeleteDialogOpen = true; deleteConfirmName = ''"
        >
          Удалить пространство
        </v-btn>
      </div>

      <!-- Вариант 2: Участник или Админ (Выход из организации) -->
      <div v-else class="d-flex align-center justify-space-between flex-wrap ga-4">
        <div>
          <div class="font-weight-bold text-body-1">Покинуть пространство</div>
          <div class="text-caption text-medium-emphasis">
            Вы потеряете доступ к проектам и отслеживанию времени в этой организации.
          </div>
        </div>

        <v-btn
          color="error"
          variant="tonal"
          class="text-none font-weight-bold px-4 rounded-lg"
          @click="isLeaveDialogOpen = true"
        >
          Покинуть пространство
        </v-btn>
      </div>
    </v-card>

    <!-- Диалог подтверждения выхода из пространства -->
    <v-dialog v-model="isLeaveDialogOpen" max-width="420">
      <v-card class="bg-surface rounded-xl border pa-1">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          Покинуть пространство?
        </v-card-title>
        <v-card-text class="px-5 text-medium-emphasis">
          Вы уверены, что хотите выйти из организации <b>{{ currentWorkspace?.name }}</b>? Вы сможете вернуться только по повторному приглашению администратора.
        </v-card-text>
        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer></v-spacer>
          <v-btn variant="text" class="text-none" @click="isLeaveDialogOpen = false">Отмена</v-btn>
          <v-btn
            color="error"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            :loading="leaveMutation.isPending.value"
            @click="leaveMutation.mutate()"
          >
            Покинуть
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Диалог подтверждения удаления пространства -->
    <v-dialog v-model="isDeleteDialogOpen" max-width="460">
      <v-card class="bg-surface rounded-xl border pa-1">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold text-error">
          Удалить пространство?
        </v-card-title>
        <v-card-text class="px-5 text-medium-emphasis">
          <p class="mb-3">
            Это действие <b>нельзя отменить</b>. Будут навсегда удалены все связанные проекты и записи учета времени.
          </p>
          <p class="mb-2 text-caption font-weight-medium">
            Для подтверждения введите название пространства: <span class="text-primary font-weight-bold">{{ currentWorkspace?.name }}</span>
          </p>
          <input
            v-model="deleteConfirmName"
            type="text"
            class="custom-input w-100"
            :placeholder="currentWorkspace?.name"
          />
        </v-card-text>
        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer></v-spacer>
          <v-btn variant="text" class="text-none" @click="isDeleteDialogOpen = false">Отмена</v-btn>
          <v-btn
            color="error"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            :loading="deleteWorkspaceMutation.isPending.value"
            :disabled="deleteConfirmName !== currentWorkspace?.name"
            @click="deleteWorkspaceMutation.mutate()"
          >
            Удалить навсегда
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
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

.danger-zone-card {
  border-color: rgba(239, 68, 68, 0.3) !important;
}

.w-100 {
  width: 100%;
}

</style>