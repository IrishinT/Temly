<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { getPaletteColorHex } from '@/common/utils/colors'
import type { RoleChange, WorkspaceMemberResponse, WorkspaceRole } from '@/modules/workspace/types'

const props = withDefaults(defineProps<{
  member: WorkspaceMemberResponse
  // Идет ли сейчас смена роли именно этого участника
  updating?: boolean
  canManageMembers?: boolean
  uiKitDemo?: boolean
}>(), { canManageMembers: undefined })

const emit = defineEmits<{
  (e: 'change-role', change: RoleChange): void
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
  if (!(props.canManageMembers ?? workspaceStore.canManageMembers)) return false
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

// Подпись текущей роли участника для нередактируемого поля
const memberRoleTitle = computed(() => {
  const roles: { title: string; value: WorkspaceRole }[] = [
    { title: t('team.roleOwner'), value: 'OWNER' },
    { title: t('team.roleAdmin'), value: 'ADMIN' },
    { title: t('team.roleManager'), value: 'MANAGER' },
    { title: t('team.roleMember'), value: 'MEMBER' }
  ]
  return roles.find((role) => role.value === props.member.role)?.title ?? ''
})

// Единственный пункт для нередактируемого поля: текущая роль участника
const lockedRoleItems = computed(() => [{ title: memberRoleTitle.value, value: props.member.role }])

// Иконка роли: одна и та же в селекте и в тексте
const ROLE_ICONS: Record<WorkspaceRole, string> = {
  OWNER: 'mdi-crown-outline',
  ADMIN: 'mdi-shield-account-outline',
  MANAGER: 'mdi-account-supervisor-outline',
  MEMBER: 'mdi-account-outline'
}

// Цвета ролей: одна гамма вокруг фирменного фиолетового, по убыванию важности роли.
// Участник остается обычным цветом текста, без выделения.
const ROLE_COLORS: Record<WorkspaceRole, string> = {
  OWNER: getPaletteColorHex('COLOR_14'),
  ADMIN: getPaletteColorHex('COLOR_13'),
  MANAGER: getPaletteColorHex('COLOR_12'),
  MEMBER: 'var(--ui-kit-text-primary)'
}

function roleIcon(value: unknown) {
  return ROLE_ICONS[value as WorkspaceRole]
}

function roleColor(value: unknown) {
  return ROLE_COLORS[value as WorkspaceRole]
}

// Инициалы из имени и фамилии, если имени нет - из почты
function getInitials(name: string, email: string) {
  const source = name.trim() || email
  const parts = source.split(/\s+/).filter(Boolean)
  if (parts.length >= 2) {
    return (parts[0][0] + parts[1][0]).toUpperCase()
  }
  return source.substring(0, 2).toUpperCase()
}

function formatDate(iso: string) {
  return dayjs(iso).format('D MMMM YYYY')
}

function onRoleSelect(newRole: WorkspaceRole) {
  if (newRole !== props.member.role) {
    emit('change-role', { member: props.member, role: newRole })
  }
}
</script>

<template>
  <tr class="member-row">
    <!-- Аватар и имя -->
    <td class="py-3">
      <div class="d-flex align-center ga-3 text-truncate">
        <v-avatar color="var(--ui-kit-selection-bg)" size="36" class="flex-shrink-0">
          <span class="text-primary font-weight-bold text-caption">
            {{ getInitials(member.userName, member.email) }}
          </span>
        </v-avatar>
        <span
          class="member-name font-weight-medium text-truncate"
          :title="member.userName || member.email"
        >
          {{ member.userName || member.email }}
        </span>
        <!-- Приглушённая пометка после имени, без бейджа -->
        <span v-if="isCurrentUser" class="text-medium-emphasis ml-1 flex-shrink-0">
          ({{ t('team.youBadge') }})
        </span>
      </div>
    </td>

    <!-- Email -->
    <td class="text-medium-emphasis text-truncate">
      {{ member.email }}
    </td>

    <!-- Роль: редактируемая - селект, нередактируемая - то же поле без стрелки -->
    <td class="py-2">
      <v-select
        :model-value="member.role"
        :items="canManage ? roleOptions : lockedRoleItems"
        item-title="title"
        item-value="value"
        density="compact"
        variant="outlined"
        hide-details
        :readonly="!canManage"
        :menu-icon="canManage ? '$dropdown' : ''"
        :loading="updating"
        :disabled="updating"
        class="role-select-field"
        :class="{ 'role-select-locked': !canManage }"
        @update:model-value="onRoleSelect"
      >
        <template #selection="{ item }">
          <span class="d-inline-flex align-center ga-2" :style="{ color: roleColor(item.value) }">
            <v-icon :icon="roleIcon(item.value)" size="16" />
            {{ item.title }}
          </span>
        </template>
        <template #item="{ props: itemProps, item }">
          <v-list-item
            v-bind="itemProps"
            :prepend-icon="roleIcon(item.value)"
            :base-color="roleColor(item.value)"
          />
        </template>
        <template v-if="!canManage" #append-inner>
          <v-icon icon="mdi-lock-outline" size="16" class="text-medium-emphasis" :title="t('team.roleLocked')" />
        </template>
      </v-select>
    </td>

    <!-- Дата добавления -->
    <td class="text-medium-emphasis text-no-wrap">
      {{ formatDate(member.joinedAt) }}
    </td>

    <!-- Кнопка исключения из команды -->
    <td class="text-right">
      <v-tooltip v-if="uiKitDemo && canManage" :text="t('team.removeMemberTooltip')" content-class="ui-kit-invitation-tooltip">
        <template #activator="{ props: tooltipProps }">
          <v-btn v-bind="tooltipProps" icon="mdi-account-remove-outline" variant="text" size="small" class="ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-delete" :aria-label="t('team.removeMemberTooltip')" @click="emit('remove', member)" />
        </template>
      </v-tooltip>
      <v-btn v-else-if="canManage" icon="mdi-account-remove-outline" variant="text" size="small" color="error" :title="t('team.removeFromTeam')" @click="emit('remove', member)" />
    </td>
  </tr>
</template>

<style scoped>
.member-row td {
  border-bottom: 1px solid var(--ui-kit-border) !important;
  color: var(--ui-kit-text-primary);
}

/* min-width: 0 нужен, чтобы имя в flex-контейнере могло сжиматься и обрезаться */
.member-name {
  min-width: 0;
  flex: 0 1 auto;
}
.member-row:last-child td {
  border-bottom: none !important;
}

.text-primary {
  color: var(--ui-kit-primary);
}

.role-select-field {
  width: 100%;
  max-width: 190px;
}

/* Поле селекта и поле только для чтения выглядят одинаково */
.role-select-field :deep(.v-field) {
  background-color: var(--ui-kit-surface) !important;
  border-radius: 8px;
  font-size: 0.85rem;
  color: var(--ui-kit-text-primary);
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

/* Нередактируемая роль: без стрелки, без реакции на наведение */
.role-select-locked :deep(.v-select__menu-icon) {
  display: none;
}

.role-select-locked :deep(.v-field) {
  cursor: default;
}

.role-select-locked :deep(.v-field:hover .v-field__outline) {
  --v-field-border-opacity: 0.2;
}
</style>
