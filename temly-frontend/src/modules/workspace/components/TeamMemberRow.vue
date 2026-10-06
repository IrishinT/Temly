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
  (e: 'remove', member: WorkspaceMemberResponse): void
}>()

const { t } = useI18n()
const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()

const isCurrentUser = computed(() => props.member.userId === authStore.user?.id)

// Строгая логика доступа к управлению участником
const canManage = computed(() => {
  // Нельзя управлять собой и Владельцем
  if (isCurrentUser.value || props.member.role === 'OWNER') return false
  // Нет базовых прав на управление командой?
  if (!workspaceStore.canManageMembers) return false
  // Админ не может управлять другими Админами
  if (workspaceStore.currentRole === 'ADMIN' && props.member.role === 'ADMIN') return false
  
  return true
})

// Динамический список доступных ролей для назначения
const roleOptions = computed(() => {
  const options = [
    { title: t('team.roleMember'), value: 'MEMBER' as WorkspaceRole },
    { title: t('team.roleManager'), value: 'MANAGER' as WorkspaceRole }
  ]
  
  // Только Владелец может назначать новых Админов
  if (workspaceStore.isOwner) {
    options.push({ title: t('team.roleAdmin'), value: 'ADMIN' as WorkspaceRole })
  }
  
  return options
})

function getInitials(email: string) {
  return email.substring(0, 2).toUpperCase()
}

function formatDate(iso: string) {
  return dayjs(iso).format('D MMMM YYYY')
}

function getRoleLabel(role: WorkspaceRole) {
  if (role === 'OWNER') return t('team.roleOwner')
  if (role === 'ADMIN') return t('team.roleAdmin')
  if (role === 'MANAGER') return t('team.roleManager')
  return t('team.roleMember')
}

function getRoleColor(role: WorkspaceRole) {
  if (role === 'OWNER') return 'primary'
  if (role === 'ADMIN') return 'info'
  if (role === 'MANAGER') return 'success'
  return 'default'
}

function onRoleSelect(newRole: WorkspaceRole) {
  if (newRole !== props.member.role) {
    emit('change-role', { userId: props.member.userId, role: newRole })
  }
}
</script>

<template>
  <tr class="member-row">
    <!-- Аватар и Email -->
    <td class="py-3">
      <div class="d-flex align-center ga-3 text-truncate">
        <v-avatar color="var(--accent-bg)" size="36" class="flex-shrink-0">
          <span class="text-primary font-weight-bold text-caption">
            {{ getInitials(member.email) }}
          </span>
        </v-avatar>
        <span class="font-weight-medium text-truncate">{{ member.email }}</span>
        <v-chip
          v-if="isCurrentUser"
          size="x-small"
          color="primary"
          variant="tonal"
          class="ml-2 font-weight-bold flex-shrink-0"
        >
          {{ t('team.youBadge') }}
        </v-chip>
      </div>
    </td>

    <!-- Роль -->
    <td class="py-2">
      <v-select
        v-if="canManage"
        :model-value="member.role"
        :items="roleOptions"
        item-title="title"
        item-value="value"
        density="compact"
        variant="outlined"
        hide-details
        class="role-select-field"
        @update:model-value="onRoleSelect"
      >
        <template #prepend-inner>
          <v-icon icon="mdi-shield-account-outline" size="18" class="text-medium-emphasis" />
        </template>
      </v-select>

      <v-chip
        v-else
        :color="getRoleColor(member.role)"
        size="small"
        variant="tonal"
        class="font-weight-bold text-uppercase"
      >
        {{ getRoleLabel(member.role) }}
      </v-chip>
    </td>

    <!-- Дата добавления -->
    <td class="text-medium-emphasis text-no-wrap">
      {{ formatDate(member.joinedAt) }}
    </td>

    <!-- Кнопка исключения из команды -->
    <td class="text-right">
      <v-btn
        v-if="canManage"
        icon="mdi-account-remove-outline"
        variant="text"
        size="small"
        color="error"
        :title="t('team.removeFromTeam')"
        @click="emit('remove', member)"
      />
    </td>
  </tr>
</template>

<style scoped>
/* Стили остаются без изменений */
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

.role-select-field {
  width: 100%;
  max-width: 190px;
}

.role-select-field :deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 8px;
  font-size: 0.85rem;
  color: var(--text-h);
}

.role-select-field :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.role-select-field :deep(.v-field:hover .v-field__outline) {
  --v-field-border-opacity: 0.5;
}

.role-select-field :deep(.v-select__selection-text) {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 0.85rem;
  font-weight: 500;
}
</style>