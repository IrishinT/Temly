<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import type {
  WorkspaceMemberResponse,
  RoleChange,
  InvitationResponse,
  CreateInvitationRequest,
  CreateInvitationResponse,
  ReissueInvitationResponse
} from '@/modules/workspace/types'
import CreateWorkspaceDialog from './components/CreateWorkspaceDialog.vue'
import InviteMemberDialog from './components/InviteMemberDialog.vue'
import ReissueInvitationDialog from './components/ReissueInvitationDialog.vue'
import RevokeInvitationDialog from './components/RevokeInvitationDialog.vue'
import RemoveMemberDialog from './components/RemoveMemberDialog.vue'
import ChangeRoleDialog from './components/ChangeRoleDialog.vue'
import TeamMemberRow from './components/TeamMemberRow.vue'
import { useWorkspaceUsage, isUsageFull } from '@/modules/limits/composables/useWorkspaceUsage'
import UsageChips from '@/modules/limits/components/UsageChips.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import WorkspaceMembersSkeleton from './components/WorkspaceMembersSkeleton.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()
const notify = useNotificationStore()

const { data: usage } = useWorkspaceUsage()
const isMembersLimitReached = computed(() => isUsageFull(usage.value?.members))
const usageItems = computed(() => [{ label: t('settings.limitsMembers'), item: usage.value?.members }])

const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const canManageMembers = computed(() => !isPersonal.value && workspaceStore.canManageMembers)

const isInviteDialogOpen = ref(false)
const inviteError = ref('')
const createdInvitation = ref<CreateInvitationResponse | null>(null)

const isCreateDialogOpen = ref(false)
const deleteTarget = ref<WorkspaceMemberResponse | null>(null)
const roleTarget = ref<RoleChange | null>(null)

const reissueTarget = ref<InvitationResponse | null>(null)
const reissueResult = ref<ReissueInvitationResponse | null>(null)
const revokeTarget = ref<InvitationResponse | null>(null)

const displayWorkspaceName = computed(() => {
  const ws = workspaceStore.currentWorkspace
  if (!ws) return ''
  return ws.isPersonal ? t('workspace.personal') : ws.name
})

const { data: members, isLoading, isError, refetch: refetchMembers } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: computed(() => !isPersonal.value)
})

const {
  data: invitations,
  isLoading: isInvitationsLoading,
  isError: isInvitationsError,
  refetch: refetchInvitations
} = useQuery({
  queryKey: ['invitations', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<InvitationResponse[]>('/invitations')
    return res.data
  },
  enabled: canManageMembers
})

const createInvitationMutation = useMutation({
  mutationFn: async (payload: CreateInvitationRequest) => {
    const res = await api.post<CreateInvitationResponse>('/invitations', payload)
    return res.data
  },
  onSuccess: (data) => {
    createdInvitation.value = data
    inviteError.value = ''
    queryClient.invalidateQueries({ queryKey: ['invitations', workspaceStore.activeWorkspaceId] })
    queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
  },
  onError: (err: unknown) => {
    inviteError.value = getApiErrorMessage(err) || t('team.addMemberError')
    refreshAfterApiError(queryClient, err)
  }
})

const reissueInvitationMutation = useMutation({
  mutationFn: async (id: number) => {
    const res = await api.post<ReissueInvitationResponse>(`/invitations/${id}/reissue`)
    return res.data
  },
  onSuccess: (data) => {
    reissueResult.value = data
    queryClient.invalidateQueries({ queryKey: ['invitations', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: unknown) => {
    reissueTarget.value = null
    notify.error(getApiErrorMessage(err) || t('team.reissueError'))
    refreshAfterApiError(queryClient, err)
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  }
})

const revokeInvitationMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/invitations/${id}`),
  onSuccess: () => {
    revokeTarget.value = null
    notify.success(t('team.revokeSuccess'))
    queryClient.invalidateQueries({ queryKey: ['invitations', workspaceStore.activeWorkspaceId] })
    queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
  },
  onError: (err: unknown) => {
    revokeTarget.value = null
    notify.error(getApiErrorMessage(err) || t('team.revokeError'))
    refreshAfterApiError(queryClient, err)
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  }
})

const updateRoleMutation = useMutation({
  mutationFn: ({ member, role }: RoleChange) =>
    api.patch(`/members/${member.userId}/role`, { role }),
  onSuccess: () => {
    roleTarget.value = null
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    notify.success(t('team.roleUpdated'))
  },
  onError: (err: unknown) => {
    roleTarget.value = null
    notify.error(getApiErrorMessage(err) || t('team.updateRoleError'))
    refreshAfterApiError(queryClient, err)
  }
})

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
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('team.removeMemberError'))
    refreshAfterApiError(queryClient, err)
  }
})

function formatDate(iso: string) {
  return dayjs(iso).format('D MMMM YYYY')
}

function formatDateTime(iso: string) {
  return dayjs(iso).format('D MMMM YYYY, HH:mm')
}

function isInviteExpired(expiresAt: string) {
  return dayjs(expiresAt).isBefore(dayjs())
}

function openReissueDialog(inv: InvitationResponse) {
  reissueResult.value = null
  reissueTarget.value = inv
}

function closeReissueDialog() {
  reissueTarget.value = null
  reissueResult.value = null
}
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
            color="var(--primary)"
          />
          {{ displayWorkspaceName }}
        </span>
      </h2>

      <BaseButton
        v-if="canManageMembers"
        kind="primary"
        prepend-icon="mdi-account-plus-outline"
        :disabled="isMembersLimitReached"
        :title="isMembersLimitReached ? t('common.limitReached') : undefined"
        @click="isInviteDialogOpen = true"
      >
        {{ t('team.inviteMember') }}
      </BaseButton>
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
      <BaseButton kind="primary" prepend-icon="mdi-plus" @click="isCreateDialogOpen = true">
        {{ t('team.createWorkspace') }}
      </BaseButton>
    </v-card>

    <!-- Основной контент для командного пространства -->
    <div v-else class="d-flex flex-column ga-6">
      <!-- Таблица текущих участников -->
      <div>
        <WorkspaceMembersSkeleton v-if="isLoading" />

        <div v-else-if="isError" class="d-flex flex-column align-center justify-center ga-3 py-8">
          <EmptyState bare icon="mdi-alert-circle-outline" :title="t('team.loadError')" />
          <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="refetchMembers">{{ t('team.retry') }}</BaseButton>
        </div>

        <div v-else class="members-content">
          <v-card variant="flat" class="border rounded-xl bg-surface overflow-hidden">
            <v-table class="bg-transparent members-table">
              <thead>
                <tr>
                  <th class="text-left font-weight-bold" style="width: 220px;">{{ t('team.tableUser') }}</th>
                  <th class="text-left font-weight-bold" style="width: 280px;">{{ t('team.tableEmail') }}</th>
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
                  @remove="deleteTarget = $event"
                />
              </tbody>
            </v-table>
          </v-card>
        </div>
      </div>

      <!-- Секция ожидающих приглашений (всегда видна для OWNER и ADMIN) -->
      <div v-if="canManageMembers">
        <v-card variant="flat" class="border rounded-xl bg-surface overflow-hidden">
          <div class="d-flex align-center justify-space-between px-4 py-3 border-b">
            <div class="d-flex align-center ga-2">
              <v-icon icon="mdi-email-fast-outline" size="20" color="primary" />
              <span class="text-subtitle-1 font-weight-bold text-h">
                {{ t('team.pendingInvitationsTitle') }}
              </span>
              <span v-if="invitations?.length" class="pending-count">
                {{ invitations.length }}
              </span>
            </div>
          </div>

          <div v-if="isInvitationsLoading" class="d-flex align-center justify-center pa-8"><LoadingIndicator>{{ t('common.loading') }}</LoadingIndicator></div>

          <div v-else-if="isInvitationsError" class="d-flex flex-column align-center justify-center ga-3 py-8">
            <EmptyState bare icon="mdi-alert-circle-outline" :title="t('team.invitationsLoadError')" />
            <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="refetchInvitations">{{ t('team.retry') }}</BaseButton>
          </div>

          <EmptyState v-else-if="!invitations || invitations.length === 0" bare icon="mdi-email-outline" :title="t('team.noPendingInvitations')" min-height="180px" />

          <v-table v-else class="bg-transparent members-table">
            <thead>
              <tr>
                <th class="text-left font-weight-bold" style="width: 280px;">{{ t('team.tableEmail') }}</th>
                <th class="text-left font-weight-bold" style="width: 200px;">{{ t('team.tableInvitedBy') }}</th>
                <th class="text-left font-weight-bold" style="width: 140px;">{{ t('team.tableSentAt') }}</th>
                <th class="text-left font-weight-bold" style="width: 200px;">{{ t('team.tableExpiresAt') }}</th>
                <th class="text-right font-weight-bold" style="width: 110px;"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="inv in invitations" :key="inv.id" class="invite-row">
                <td class="py-3 font-weight-medium text-truncate" :title="inv.email">
                  {{ inv.email }}
                </td>
                <td class="text-medium-emphasis text-truncate">{{ inv.invitedByUserName }}</td>
                <td class="text-medium-emphasis text-no-wrap">{{ formatDate(inv.createdAt) }}</td>
                <td class="text-no-wrap">
                  <span :class="isInviteExpired(inv.expiresAt) ? 'text-error font-weight-medium' : 'text-medium-emphasis'">
                    {{
                      isInviteExpired(inv.expiresAt)
                        ? t('team.inviteExpired')
                        : formatDateTime(inv.expiresAt)
                    }}
                  </span>
                </td>
                <td class="text-right">
                  <div class="d-inline-flex align-center ga-1">
                    <v-tooltip :text="t('team.reissueLink')" content-class="edited-tooltip">
                      <template #activator="{ props }"><BaseButton v-bind="props" kind="ghost" compact icon="mdi-link-variant-plus" :aria-label="t('team.reissueLink')" @click="openReissueDialog(inv)" /></template>
                    </v-tooltip>
                    <v-tooltip :text="t('team.revokeInvite')" content-class="edited-tooltip">
                      <template #activator="{ props }"><BaseButton v-bind="props" kind="ghost" compact icon="mdi-close-circle-outline" class="ui-kit-entity-action-delete" :aria-label="t('team.revokeInvite')" @click="revokeTarget = inv" /></template>
                    </v-tooltip>
                  </div>
                </td>
              </tr>
            </tbody>
          </v-table>
        </v-card>
      </div>
    </div>

    <CreateWorkspaceDialog v-model="isCreateDialogOpen" />

    <InviteMemberDialog
      v-model="isInviteDialogOpen"
      :loading="createInvitationMutation.isPending.value"
      :error="inviteError"
      :created-invitation="createdInvitation"
      @submit="createInvitationMutation.mutate($event)"
      @reset="createdInvitation = null"
      @clear-error="inviteError = ''"
    />

    <ReissueInvitationDialog
      :target="reissueTarget"
      :loading="reissueInvitationMutation.isPending.value"
      :result="reissueResult"
      @close="closeReissueDialog"
      @confirm="reissueInvitationMutation.mutate($event)"
    />

    <RevokeInvitationDialog
      :target="revokeTarget"
      :loading="revokeInvitationMutation.isPending.value"
      @close="revokeTarget = null"
      @confirm="revokeInvitationMutation.mutate($event)"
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
  color: var(--text-secondary) !important;
  font-size: 0.85rem !important;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  border-bottom: 1px solid var(--border) !important;
  white-space: nowrap;
}

.invite-row td {
  border-bottom: 1px solid var(--border) !important;
  color: var(--text-primary);
}

.invite-row:last-child td {
  border-bottom: none !important;
}

.border-b {
  border-bottom: 1px solid var(--border);
}

.text-h {
  color: var(--text-primary);
}

.pending-count {
  background: rgba(255, 255, 255, 0.08);
  color: var(--text-primary);
  font-size: 0.75rem;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 12px;
}

.team-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.text-primary {
  color: var(--primary);
}

.team-placeholder-card {
  background: var(--surface) !important;
  border: 1px dashed var(--border) !important;
}

.bg-surface {
  background: var(--surface) !important;
}
</style>
