<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMutation } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import type { WorkspaceResponse, UpdateWorkspaceRequest } from '@/modules/workspace/types'
import { useWorkspaceUsage, isUsageFull, usagePercent } from '@/modules/limits/composables/useWorkspaceUsage'
import type { UsageItem } from '@/modules/limits/types'
import TransferOwnershipDialog from './components/TransferOwnershipDialog.vue'
import DeleteWorkspaceDialog from './components/DeleteWorkspaceDialog.vue'
import LeaveWorkspaceDialog from './components/LeaveWorkspaceDialog.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const currentWorkspace = computed(() => workspaceStore.currentWorkspace)
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)

// Используем новые RBAC геттеры
const canEditSettings = computed(() => workspaceStore.canManageWorkspaceSettings)

// Локальное имя для редактирования
const workspaceName = ref(currentWorkspace.value?.name || '')
const isLeaveDialogOpen = ref(false)
const isDeleteDialogOpen = ref(false)
const isTransferDialogOpen = ref(false)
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

const displayWorkspaceName = computed(() => {
  const ws = currentWorkspace.value
  if (!ws) return ''
  return ws.isPersonal ? t('workspace.personal') : ws.name
})

// Мутация переименования
const renameMutation = useMutation({
  mutationFn: (payload: UpdateWorkspaceRequest) =>
    api.put<WorkspaceResponse>(`/workspaces/${workspaceStore.activeWorkspaceId}`, payload),
  onSuccess: async () => {
    notify.success(t('settings.savedSuccess'))
    await workspaceStore.fetchWorkspaces()
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || t('settings.saveError'))
  }
})

function handleSave() {
  if (!workspaceName.value.trim() || !canEditSettings.value || !isNameChanged.value) return
  renameMutation.mutate({ name: workspaceName.value.trim() })
}

const { data: usage, error: usageError } = useWorkspaceUsage()

const usageRows = computed(() => {
  if (!usage.value) return []
  return [
    { key: 'clients', label: t('settings.limitsClients'), item: usage.value.clients },
    { key: 'projects', label: t('settings.limitsProjects'), item: usage.value.projects },
    { key: 'tags', label: t('settings.limitsTags'), item: usage.value.tags },
    { key: 'members', label: t('settings.limitsMembers'), item: usage.value.members }
  ]
})

function formatUsage(item: UsageItem) {
  if (item.limit < 0) return t('settings.limitsUnlimited')
  return t('settings.limitsOf', { used: item.used ?? 0, limit: item.limit })
}

</script>

<template>
  <div class="settings-view">
    <!-- Шапка с иконкой типа пространства -->
    <header class="mb-6">
      <h2 class="d-flex align-center ga-2 flex-wrap mb-0">
        <span>{{ t('settings.title') }}</span>
        <span class="d-inline-flex align-center ga-1 text-primary">
          <v-icon
            :icon="isPersonal ? 'mdi-account' : 'mdi-domain'"
            size="24"
            color="var(--accent)"
          />
          {{ displayWorkspaceName }}
        </span>
      </h2>
    </header>

    <!-- Карточка 1: Основная информация и переименование -->
    <v-card class="bg-surface rounded-xl border pa-6 mb-6" elevation="0">
      <div class="d-flex align-center justify-space-between mb-4 flex-wrap ga-2">
        <h3 class="text-h6 font-weight-bold">{{ t('settings.generalInfo') }}</h3>
      </div>

      <v-divider class="mb-5"></v-divider>

      <!-- Форма переименования -->
      <form @submit.prevent="handleSave" class="settings-form">
        <div class="input-group">
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ t('settings.workspaceNameLabel') }}
          </label>
          
          <div class="d-flex ga-3 align-center flex-wrap flex-sm-nowrap">
            <input
              v-model="workspaceName"
              type="text"
              class="custom-input"
              :placeholder="t('settings.workspaceNamePlaceholder')"
              :disabled="!canEditSettings"
              required
            />

            <v-btn
              v-if="canEditSettings"
              type="submit"
              color="primary"
              variant="flat"
              class="text-none font-weight-bold px-5 rounded-lg action-btn"
              :loading="renameMutation.isPending.value"
              :disabled="!isNameChanged || !workspaceName.trim()"
            >
              {{ t('settings.save') }}
            </v-btn>
          </div>
        </div>

        <!-- Поясняющие подсказки -->
        <p v-if="isPersonal" class="text-caption text-medium-emphasis mt-2 mb-0">
          <v-icon icon="mdi-information-outline" size="14" class="mr-1" />
          {{ t('settings.personalNotice') }}
        </p>
        <p v-else-if="!canEditSettings" class="text-caption text-medium-emphasis mt-2 mb-0">
          <v-icon icon="mdi-lock-outline" size="14" class="mr-1" />
          {{ t('settings.permissionNotice') }}
        </p>
      </form>
    </v-card>

    <!-- Карточка 2: Лимиты пространства и заглушка расширенных настроек, на широких экранах рядом -->
    <v-row no-gutters>
      <v-col cols="12" md="6" class="pb-4 pe-md-2">
    <v-card class="bg-surface rounded-xl border pa-6 h-100" elevation="0">
      <h3 class="text-h6 font-weight-bold mb-2">{{ t('settings.limitsTitle') }}</h3>
      <p class="text-caption text-medium-emphasis mb-4">{{ t('settings.limitsDesc') }}</p>

      <p v-if="usageError" class="text-body-2 text-error mb-0">{{ t('settings.limitsLoadError') }}</p>
      <div v-else-if="usage" class="d-flex flex-column ga-5">
        <div v-for="row in usageRows" :key="row.key">
          <div class="d-flex justify-space-between ga-4 mb-2">
            <span class="text-body-2">{{ row.label }}</span>
            <span class="text-body-2 font-weight-bold">{{ formatUsage(row.item) }}</span>
          </div>
          <v-progress-linear
            v-if="row.item.limit >= 0"
            :model-value="usagePercent(row.item)"
            :color="isUsageFull(row.item) ? 'error' : 'primary'"
            bg-color="primary"
            bg-opacity="0.15"
            rounded
            height="6"
          />
        </div>
      </div>
      <v-progress-circular v-else indeterminate size="20" color="primary" />
    </v-card>
      </v-col>

      <v-col cols="12" md="6" class="pb-4 ps-md-2">
        <v-card class="bg-surface rounded-xl border pa-6 h-100" elevation="0">
          <div class="d-flex align-center justify-space-between ga-3 mb-2">
            <h3 class="text-h6 font-weight-bold">{{ t('settings.advancedTitle') }}</h3>
            <v-chip size="small" variant="tonal" color="primary">{{ t('settings.comingSoon') }}</v-chip>
          </div>
        </v-card>
      </v-col>
    </v-row>

    <!-- Карточка 3: Опасная зона (скрыта для Personal-пространства) -->
    <v-card v-if="!isPersonal" class="bg-surface rounded-xl border danger-zone-card pa-6" elevation="0">
      <h3 class="text-h6 font-weight-bold text-error mb-2 d-flex align-center ga-2">
        <v-icon icon="mdi-alert-octagon-outline" size="22" color="error" />
        {{ t('settings.dangerZone') }}
      </h3>
      <p class="text-caption text-medium-emphasis mb-4">
        {{ t('settings.dangerZoneDesc') }}
      </p>

      <v-divider class="mb-5"></v-divider>

      <div class="d-flex flex-column ga-5">
        <!-- 1. Передача владения (Только для Owner) -->
        <div v-if="workspaceStore.canTransferOwnership" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.transferOwnership') }}</div>
            <div class="text-caption text-medium-emphasis">
              {{ t('settings.transferOwnershipDesc') }}
            </div>
          </div>

          <v-btn
            color="error"
            variant="tonal"
            class="text-none font-weight-bold px-4 rounded-lg"
            @click="isTransferDialogOpen = true"
          >
            {{ t('settings.transferBtn') }}
          </v-btn>
        </div>

        <v-divider v-if="workspaceStore.canTransferOwnership"></v-divider>

        <!-- 2. Удаление пространства (Только для Owner) -->
        <div v-if="workspaceStore.canDeleteWorkspace" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.deleteWorkspace') }}</div>
            <div class="text-caption text-medium-emphasis">
              {{ t('settings.deleteWorkspaceDesc') }}
            </div>
          </div>

          <v-btn
            color="error"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            @click="isDeleteDialogOpen = true; deleteConfirmName = ''"
          >
            {{ t('settings.deleteBtn') }}
          </v-btn>
        </div>

        <!-- 3. Выход из пространства (Для всех кроме Owner) -->
        <div v-if="workspaceStore.canLeaveWorkspace" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.leaveWorkspace') }}</div>
            <div class="text-caption text-medium-emphasis">
              {{ t('settings.leaveWorkspaceDesc') }}
            </div>
          </div>

          <v-btn
            color="error"
            variant="tonal"
            class="text-none font-weight-bold px-4 rounded-lg"
            @click="isLeaveDialogOpen = true"
          >
            {{ t('settings.leaveBtn') }}
          </v-btn>
        </div>
      </div>
    </v-card>

    <!-- Диалог подтверждения выхода из пространства -->
    <LeaveWorkspaceDialog v-model="isLeaveDialogOpen" :workspace-name="currentWorkspace?.name" />

    <!-- Диалог подтверждения передачи прав -->
    <TransferOwnershipDialog v-model="isTransferDialogOpen" />

    <!-- Диалог подтверждения удаления пространства -->
    <DeleteWorkspaceDialog v-model="isDeleteDialogOpen" :workspace-name="currentWorkspace?.name" />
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

</style>