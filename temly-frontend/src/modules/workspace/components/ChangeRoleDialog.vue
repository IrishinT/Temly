<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { RoleChange, WorkspaceRole } from '@/modules/workspace/types'

const props = defineProps<{
  target: RoleChange | null
  loading: boolean
  cancelVariant?: 'text' | 'tonal' | 'outlined'
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'confirm', change: RoleChange): void
}>()

const { t } = useI18n()

const ROLE_LABEL_KEYS: Record<WorkspaceRole, string> = {
  OWNER: 'team.roleOwner',
  ADMIN: 'team.roleAdmin',
  MANAGER: 'team.roleManager',
  MEMBER: 'team.roleMember'
}

const roleLabel = computed(() => (props.target ? t(ROLE_LABEL_KEYS[props.target.role]) : ''))
</script>

<template>
  <v-dialog :model-value="!!target" max-width="420" @update:model-value="emit('close')">
    <v-card class="bg-surface rounded-xl border pa-1 ui-kit-confirmation-dialog ui-kit-confirmation-neutral">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold ui-kit-confirmation-title">
        {{ t('team.changeRoleTitle') }}
      </v-card-title>
      <v-card-text class="px-5 text-medium-emphasis">
        {{ t('team.changeRoleDesc', { email: target?.member.email ?? '', role: roleLabel }) }}
      </v-card-text>
      <v-card-actions class="px-5 pb-5 pt-3">
        <v-spacer></v-spacer>
        <v-btn :variant="cancelVariant ?? 'text'" class="text-none ui-kit-confirm-cancel ui-kit-secondary-action" :class="cancelVariant === 'outlined' ? 'ui-kit-outlined-action' : 'ui-kit-secondary-neutral'" :disabled="loading" @click="emit('close')">
          {{ t('team.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg ui-kit-confirm-action ui-kit-primary-action"
          :loading="loading"
          @click="target && emit('confirm', target)"
        >
          {{ t('team.changeRoleBtn') }}
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}
</style>
