<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import FormControls from '@/common/components/FormControls.vue'
import { isValidStrictEmail } from '@/common/utils/validation'
import type { CreateInvitationRequest, CreateInvitationResponse } from '@/modules/workspace/types'
import InvitationLinkDialog from './InvitationLinkDialog.vue'

const props = defineProps<{
  modelValue: boolean
  loading: boolean
  error?: string
  createdInvitation: CreateInvitationResponse | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'submit', payload: CreateInvitationRequest): void
  (e: 'reset'): void
  (e: 'clear-error'): void
}>()

const { t } = useI18n()

const email = ref('')
const touched = ref(false)

const isEmailValid = computed(() => isValidStrictEmail(email.value))

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      email.value = ''
      touched.value = false
      emit('clear-error')
      emit('reset')
    }
  }
)

function handleSubmit() {
  touched.value = true
  if (!isEmailValid.value || props.loading) return
  emit('submit', { email: email.value.trim() })
}

</script>

<template>
  <v-dialog
    :model-value="modelValue && !createdInvitation"
    max-width="480"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <DialogFrame variant="form" class="bg-surface rounded-xl border">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
        {{ t('team.inviteTitle') }}
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-3">
        <div>
          <label class="d-block mb-1 ui-kit-fill-label">
            {{ t('team.userEmailLabel') }}
          </label>
          <FormControls fill="light" typography="control">
            <v-text-field
              v-model="email"
              type="email"
              placeholder="colleague@example.com"
              :error="touched && !isEmailValid"
              :error-messages="touched && !isEmailValid ? [t('auth.invalidEmail')] : undefined"
              autofocus
              hide-details="auto"
              @update:model-value="emit('clear-error')"
              @blur="touched = true"
              @keydown.enter="handleSubmit"
            />
          </FormControls>
        </div>

        <div v-if="error" class="text-error text-caption">
          {{ error }}
        </div>
      </v-card-text>

      <DialogActions layout="form" class="px-5 pb-5 pt-3">
        <BaseButton
          kind="outlined"
          intent="cancel"
          :disabled="loading"
          @click="emit('update:modelValue', false)"
        >
          {{ t('team.cancel') }}
        </BaseButton>
        <BaseButton
          kind="primary"
          intent="confirm"
          :loading="loading"
          :disabled="!email.trim() || (touched && !isEmailValid)"
          @click="handleSubmit"
        >
          {{ t('team.createInviteBtn') }}
        </BaseButton>
      </DialogActions>
    </DialogFrame>
  </v-dialog>
  <InvitationLinkDialog
    v-if="createdInvitation"
    :model-value="modelValue"
    :title="t('team.inviteCreatedTitle')"
    :invite-url="createdInvitation.inviteUrl"
    :expires-at="createdInvitation.expiresAt"
    @close="emit('update:modelValue', false)"
  />
</template>

<style scoped>
.bg-surface {
  background: var(--surface) !important;
}
</style>
