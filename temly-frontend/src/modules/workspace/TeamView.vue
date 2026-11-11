<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n' 
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import type { WorkspaceMemberResponse, AddMemberRequest, WorkspaceRole, RoleChange } from '@/modules/workspace/types'
import CreateWorkspaceDialog from './components/CreateWorkspaceDialog.vue'
import AddMemberDialog from './components/AddMemberDialog.vue'
import RemoveMemberDialog from './components/RemoveMemberDialog.vue'
import ChangeRoleDialog from './components/ChangeRoleDialog.vue'
import TeamMemberRow from './components/TeamMemberRow.vue'
import { useWorkspaceUsage, isUsageFull } from '@/modules/limits/composables/useWorkspaceUsage'
import UsageChips from '@/modules/limits/components/UsageChips.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()
const notify = useNotificationStore()

const { data: usage } = useWorkspaceUsage()
const isMembersLimitReached = computed(() => isUsageFull(usage.value?.members))
const usageItems = computed(() => [{ label: t('settings.limitsMembers'), item: usage.value?.members }])

// Вычисляемые свойства для удобства в шаблоне
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const workspaceName = computed(() => workspaceStore.currentWorkspace?.name || '')

const isAddDialogOpen = ref(false)
const newMemberEmail = ref('')
const newMemberRole = ref<WorkspaceRole>('MEMBER')
const addError = ref('')

const isCreateDialogOpen = ref(false)

const transferTarget = ref<WorkspaceMemberResponse | null>(null)
const deleteTarget = ref<WorkspaceMemberResponse | null>(null)
const roleTarget = ref<RoleChange | null>(null)

const addMemberMutation = useMutation({
  mutationFn: (payload: AddMemberRequest) => api.post('/members', payload),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
    notify.success(t('team.memberAdded'))
    closeAddDialog()
  },
  onError: (err: any) => {
    addError.value = err.response?.data?.message || t('team.addMemberError')
  }
})

const displayWorkspaceName = computed(() => {
  const ws = workspaceStore.currentWorkspace
  if (!ws) return ''
  return ws.isPersonal ? t('workspace.personal') : ws.name
})

function closeAddDialog() {
  isAddDialogOpen.value = false
  newMemberEmail.value = ''
  newMemberRole.value = 'MEMBER'
  addError.value = ''
}

const updateRoleMutation = useMutation({
  mutationFn: ({ member, role }: RoleChange) =>
    api.patch(`/members/${member.userId}/role`, { role }),
  onSuccess: () => {
    roleTarget.value = null
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    notify.success(t('team.roleUpdated'))
  },
  onError: (err: any) => {
    roleTarget.value = null
    notify.error(err.response?.data?.message || t('team.updateRoleError'))
    refreshAfterApiError(queryClient, err)
  }
})

// Строка участника показывает загрузку только у того, чью роль меняем
function isRoleUpdating(userId: number) {
  return updateRoleMutation.isPending.value && updateRoleMutation.variables.value?.member.userId === userId
}

const removeMemberMutation = useMutation({
  mutationFn: (userId: number) => api.delete(`/members/${userId}`),
  onSuccess: () => {
    deleteTarget.value = null
    notify.success(t('team.memberRemoved'))
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || t('team.removeMemberError'))
    refreshAfterApiError(queryClient, err)
  }
})

// Загрузка участников (только для не-персональных пространств)
const { data: members, isLoading, isError } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: !isPersonal.value // В Personal-режиме API вернёт ошибку, поэтому отключаем запрос
})

</script>

<template>
  <div class="team-view">
    <header class="d-flex align-center justify-space-between mb-6 flex-wrap ga-3">
      <h2 class="d-flex align-center ga-2 flex-wrap mb-0">
        <span>{{ t('team.title') }}</span>
        <span class="d-inline-flex align-center ga-1 text-primary">
          <v-icon
            :icon="isPersonal ? 'mdi-account' : 'mdi-domain'"
            size="24"
            color="var(--accent)"
          />
          {{ displayWorkspaceName }}
        </span>
      </h2>

      <v-btn
        v-if="!isPersonal && workspaceStore.canManageMembers"
        color="primary"
        prepend-icon="mdi-account-plus-outline"
        variant="flat"
        class="text-none font-weight-bold rounded-lg px-4"
        :disabled="isMembersLimitReached"
        :title="isMembersLimitReached ? t('common.limitReached') : undefined"
        @click="isAddDialogOpen = true"
      >
        {{ t('team.addMember') }}
      </v-btn>
    </header>

    <UsageChips v-if="!isPersonal" :items="usageItems" class="mb-4" />

    <!-- Заглушка для личного пространства -->
    <v-card 
      v-if="isPersonal" 
      class="pa-10 text-center rounded-xl team-placeholder-card d-flex flex-column align-center justify-center" 
      elevation="0"
    >
      <v-icon icon="mdi-account-group-outline" size="64" class="text-medium-emphasis mb-4" />
      <h3 class="text-h5 font-weight-bold mb-2">{{ t('team.personalTitle') }}</h3>
      <p class="text-medium-emphasis mb-5" style="max-width: 440px;">
        {{ t('team.personalDesc') }}
      </p>
      <v-btn
        color="primary"
        prepend-icon="mdi-plus"
        variant="flat"
        class="text-none font-weight-bold rounded-lg px-5"
        @click="isCreateDialogOpen = true"
      >
        {{ t('team.createWorkspace') }}
      </v-btn>
    </v-card>

    <!-- Основной контент для командного пространства -->
    <div v-else>
      <div v-if="isLoading" class="d-flex align-center justify-center pa-10 text-medium-emphasis">
        <v-progress-circular indeterminate size="24" class="mr-3" color="primary"></v-progress-circular>
        <span>{{ t('team.loading') }}</span>
      </div>
      
      <v-alert
        v-else-if="isError"
        type="error"
        variant="tonal"
        class="rounded-lg"
      >
        {{ t('team.loadError') }}
      </v-alert>

      <div v-else class="members-content">
        <v-card variant="flat" class="border rounded-xl bg-surface overflow-hidden">
          <v-table class="bg-transparent members-table">
            <thead>
              <tr>
                <!-- Имя фиксированной ширины, длинное обрезается с многоточием -->
                <th class="text-left font-weight-bold" style="width: 220px;">{{ t('team.tableUser') }}</th>
                <!-- Почта фиксированной ширины, длинная обрезается с многоточием -->
                <th class="text-left font-weight-bold" style="width: 280px;">{{ t('team.tableEmail') }}</th>
                <!-- Фиксированные ширины для остальных колонок -->
                <th class="text-left font-weight-bold" style="width: 200px;">{{ t('team.tableRole') }}</th>
                <th class="text-left font-weight-bold" style="width: 160px;">{{ t('team.tableJoinedAt') }}</th>
                <th class="text-right font-weight-bold" style="width: 60px;"></th>
              </tr>
            </thead>
            <tbody>
              <TeamMemberRow
                v-for="member in members"
                :key="member.userId"
                :member="member"
                :updating="isRoleUpdating(member.userId)"
                @change-role="roleTarget = $event"
                @transfer-ownership="transferTarget = $event"
                @remove="deleteTarget = $event"
              />
            </tbody>
          </v-table>
        </v-card>
      </div>
    </div>
    <!-- Диалог добавления участника -->
    <CreateWorkspaceDialog v-model="isCreateDialogOpen" />
    <!-- Диалог подтверждения передачи прав владельца -->
    <AddMemberDialog
      v-model="isAddDialogOpen"
      :loading="addMemberMutation.isPending.value"
      :error="addError"
      @submit="addMemberMutation.mutate($event)"
      @clear-error="addError = ''"
    />

    <RemoveMemberDialog
      :target="deleteTarget"
      :loading="removeMemberMutation.isPending.value"
      @close="deleteTarget = null"
      @confirm="removeMemberMutation.mutate($event)"
    />

    <ChangeRoleDialog
      :target="roleTarget"
      :loading="updateRoleMutation.isPending.value"
      @close="roleTarget = null"
      @confirm="updateRoleMutation.mutate($event)"
    />

  </div>
</template>

<style scoped>
.members-table {
  table-layout: fixed;
  width: 100%;
}

.members-table th {
  color: var(--text) !important;
  font-size: 0.85rem !important;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  border-bottom: 1px solid var(--border) !important;
  white-space: nowrap;
}

.team-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.text-primary {
  color: var(--accent);
}

.team-placeholder-card {
  background: var(--code-bg) !important;
  border: 1px dashed var(--border) !important;
}

.bg-surface {
  background: var(--code-bg) !important;
}

.members-table th {
  color: var(--text) !important;
  font-size: 0.85rem !important;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  border-bottom: 1px solid var(--border) !important;
}
</style>