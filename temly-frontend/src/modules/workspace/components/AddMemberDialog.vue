<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { AddMemberRequest, WorkspaceRole } from '@/modules/workspace/types'

const props = defineProps<{
  modelValue: boolean
  loading: boolean
  error?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'submit', payload: AddMemberRequest): void
  (e: 'clear-error'): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const email = ref('')
const role = ref<WorkspaceRole>('MEMBER')

// Динамический список доступных ролей для приглашения
const roleOptions = computed(() => {
  const options = [
    { title: t('team.roleMember'), value: 'MEMBER' as WorkspaceRole },
    { title: t('team.roleManager'), value: 'MANAGER' as WorkspaceRole }
  ]
  
  // Только Владелец может приглашать новых Админов
  if (workspaceStore.isOwner) {
    options.push({ title: t('team.roleAdmin'), value: 'ADMIN' as WorkspaceRole })
  }
  
  return options
})

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      email.value = ''
      role.value = 'MEMBER'
      emit('clear-error')
    }
  }
)

function handleSubmit() {
  if (!email.value.trim()) return
  emit('submit', { email: email.value.trim(), role: role.value })
}
</script>

<template>
  <v-dialog
    :model-value="modelValue"
    max-width="440"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <v-card class="bg-surface rounded-xl border">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
        {{ t('team.inviteTitle') }}
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-3">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
            {{ t('team.userEmailLabel') }}
          </label>
          <input
            v-model="email"
            type="email"
            placeholder="colleague@example.com"
            class="custom-input"
            @input="emit('clear-error')"
            @keyup.enter="handleSubmit"
            autofocus
          />
        </div>

        <div>
          <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
            {{ t('team.userRoleLabel') }}
          </label>
          <v-select
            v-model="role"
            :items="roleOptions"
            item-title="title"
            item-value="value"
            density="compact"
            variant="outlined"
            hide-details
            class="role-select"
          ></v-select>
        </div>

        <div v-if="error" class="text-error text-caption">
          {{ error }}
        </div>
      </v-card-text>

      <v-card-actions class="px-5 pb-5 pt-3">
        <v-spacer></v-spacer>
        <v-btn 
          variant="text" 
          class="text-none"
          :disabled="loading"
          @click="emit('update:modelValue', false)"
        >
          {{ t('team.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg"
          :loading="loading"
          :disabled="!email.trim()"
          @click="handleSubmit"
        >
          {{ t('team.addBtn') }}
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}

.custom-input {
  width: 100%;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--accent);
}

.role-select :deep(.v-field) {
  background-color: var(--bg) !important;
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--text-h);
}

.text-error {
  color: #ef4444 !important;
}
</style>