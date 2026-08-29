<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { WorkspaceMemberResponse, WorkspaceRole } from '@/modules/workspace/types'

const props = defineProps<{
  member: WorkspaceMemberResponse
}>()

const emit = defineEmits<{
  (e: 'change-role', payload: { userId: number; role: WorkspaceRole }): void
  (e: 'transfer-ownership', member: WorkspaceMemberResponse): void
  (e: 'remove', member: WorkspaceMemberResponse): void
}>()

const { t } = useI18n()
const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()

const isCurrentUser = computed(() => props.member.userId === authStore.user?.id)

const canManage = computed(() => {
  if (isCurrentUser.value) return false
  if (props.member.role === 'OWNER') return false
  return workspaceStore.canManageWorkspace
})

const showMenu = computed(() => {
  return canManage.value || (workspaceStore.isOwner && !isCurrentUser.value)
})

function getInitials(email: string) {
  return email.substring(0, 2).toUpperCase()
}

function formatDate(iso: string) {
  return dayjs(iso).format('D MMMM YYYY')
}

function getRoleColor(role: WorkspaceRole) {
  if (role === 'OWNER') return 'primary'
  if (role === 'ADMIN') return 'info'
  return 'default'
}

function toggleRole() {
  const nextRole: WorkspaceRole = props.member.role === 'ADMIN' ? 'MEMBER' : 'ADMIN'
  emit('change-role', { userId: props.member.userId, role: nextRole })
}
</script>

<template>
  <tr class="member-row">
    <!-- Аватар и Email -->
    <td class="py-3">
      <div class="d-flex align-center ga-3">
        <v-avatar color="var(--accent-bg)" size="36">
          <span class="text-primary font-weight-bold text-caption">
            {{ getInitials(member.email) }}
          </span>
        </v-avatar>
        <span class="font-weight-medium">{{ member.email }}</span>
        <v-chip
          v-if="isCurrentUser"
          size="x-small"
          color="primary"
          variant="tonal"
          class="ml-2 font-weight-bold"
        >
          {{ t('team.youBadge') }}
        </v-chip>
      </div>
    </td>

    <!-- Роль -->
    <td>
      <v-chip
        :color="getRoleColor(member.role)"
        size="small"
        variant="tonal"
        class="font-weight-bold text-uppercase"
      >
        {{ member.role }}
      </v-chip>
    </td>

    <!-- Дата добавления -->
    <td class="text-medium-emphasis">
      {{ formatDate(member.joinedAt) }}
    </td>

    <!-- Действия -->
    <td class="text-right">
      <v-menu v-if="showMenu" location="bottom end">
        <template v-slot:activator="{ props: menuProps }">
          <v-btn
            v-bind="menuProps"
            icon="mdi-dots-vertical"
            variant="text"
            size="small"
            color="var(--text)"
          />
        </template>

        <v-list density="compact" class="action-menu-card py-1">
          <!-- Смена роли -->
          <v-list-item
            v-if="workspaceStore.canManageWorkspace && member.role !== 'OWNER'"
            @click="toggleRole"
          >
            <template v-slot:prepend>
              <v-icon
                :icon="member.role === 'ADMIN' ? 'mdi-account-arrow-down-outline' : 'mdi-shield-crown-outline'"
                size="18"
                class="mr-2"
              />
            </template>
            <v-list-item-title>
              {{ member.role === 'ADMIN' ? t('team.makeMember') : t('team.makeAdmin') }}
            </v-list-item-title>
          </v-list-item>

          <!-- Передача владения -->
          <v-list-item
            v-if="workspaceStore.isOwner"
            class="text-warning"
            @click="emit('transfer-ownership', member)"
          >
            <template v-slot:prepend>
              <v-icon icon="mdi-crown-outline" size="18" class="mr-2" color="warning" />
            </template>
            <v-list-item-title>{{ t('team.transferOwnership') }}</v-list-item-title>
          </v-list-item>

          <v-divider class="my-1"></v-divider>

          <!-- Удаление -->
          <v-list-item
            class="text-error"
            @click="emit('remove', member)"
          >
            <template v-slot:prepend>
              <v-icon icon="mdi-account-remove-outline" size="18" class="mr-2" color="error" />
            </template>
            <v-list-item-title>{{ t('team.removeFromTeam') }}</v-list-item-title>
          </v-list-item>
        </v-list>
      </v-menu>
    </td>
  </tr>
</template>

<style scoped>
.member-row td {
  border-bottom: 1px solid var(--border) !important;
  color: var(--text-h);
}

.member-row:last-child td {
  border-bottom: none !important;
}

.text-primary {
  color: var(--accent);
}

.action-menu-card {
  background: var(--card-bg) !important;
  border: 1px solid var(--border);
  border-radius: 8px;
  min-width: 210px;
}
</style>