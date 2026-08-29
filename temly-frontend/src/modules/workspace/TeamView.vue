<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n' 
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import type { WorkspaceMemberResponse, AddMemberRequest, WorkspaceRole } from '@/modules/workspace/types'
import CreateWorkspaceDialog from './components/CreateWorkspaceDialog.vue'
import AddMemberDialog from './components/AddMemberDialog.vue'
import TransferOwnershipDialog from './components/TransferOwnershipDialog.vue'
import RemoveMemberDialog from './components/RemoveMemberDialog.vue'
import TeamMemberRow from './components/TeamMemberRow.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()
const notify = useNotificationStore()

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

const addMemberMutation = useMutation({
  mutationFn: (payload: AddMemberRequest) => api.post('/members', payload),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    notify.success(t('team.memberAdded'))
    closeAddDialog()
  },
  onError: (err: any) => {
    addError.value = err.response?.data?.message || t('team.addMemberError')
  }
})

function closeAddDialog() {
  isAddDialogOpen.value = false
  newMemberEmail.value = ''
  newMemberRole.value = 'MEMBER'
  addError.value = ''
}

const updateRoleMutation = useMutation({
  mutationFn: ({ userId, role }: { userId: number; role: WorkspaceRole }) =>
    api.patch(`/members/${userId}/role`, { role }),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    notify.success(t('team.roleUpdated'))
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || t('team.updateRoleError'))
  }
})

const transferOwnershipMutation = useMutation({
  mutationFn: (userId: number) => api.post(`/members/${userId}/transfer-ownership`),
  onSuccess: async () => {
    transferTarget.value = null
    notify.success(t('team.ownershipTransferred'))
    await workspaceStore.fetchWorkspaces()
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || t('team.transferOwnershipError'))
  }
})

const removeMemberMutation = useMutation({
  mutationFn: (userId: number) => api.delete(`/members/${userId}`),
  onSuccess: () => {
    deleteTarget.value = null
    notify.success(t('team.memberRemoved'))
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || t('team.removeMemberError'))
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
      <h2>{{ t('team.title') }} <span class="text-primary">{{ workspaceName }}</span></h2>

      <v-btn
        v-if="!isPersonal && workspaceStore.canManageWorkspace"
        color="primary"
        prepend-icon="mdi-account-plus-outline"
        variant="flat"
        class="text-none font-weight-bold rounded-lg px-4"
        @click="isAddDialogOpen = true"
      >
        {{ t('team.addMember') }}
      </v-btn>
    </header>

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
                <th class="text-left font-weight-bold">{{ t('team.tableUser') }}</th>
                <th class="text-left font-weight-bold">{{ t('team.tableRole') }}</th>
                <th class="text-left font-weight-bold">{{ t('team.tableJoinedAt') }}</th>
                <th class="text-right font-weight-bold"></th>
              </tr>
            </thead>
            <tbody>
              <TeamMemberRow
                v-for="member in members"
                :key="member.userId"
                :member="member"
                @change-role="updateRoleMutation.mutate($event)"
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

    <!-- Диалог подтверждения удаления участника -->
    <TransferOwnershipDialog
      :target="transferTarget"
      :loading="transferOwnershipMutation.isPending.value"
      @close="transferTarget = null"
      @confirm="transferOwnershipMutation.mutate($event)"
    />

    <RemoveMemberDialog
      :target="deleteTarget"
      :loading="removeMemberMutation.isPending.value"
      @close="deleteTarget = null"
      @confirm="removeMemberMutation.mutate($event)"
    />

  </div>
</template>

<style scoped>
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