<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import dayjs from 'dayjs'
import { isValidStrictEmail } from '@/common/utils/validation'
import type { CreateInvitationRequest, CreateInvitationResponse } from '@/modules/workspace/types'

const props = defineProps<{
  modelValue: boolean
  loading: boolean
  error?: string
  createdInvitation: CreateInvitationResponse | null
  uiKitDemo?: boolean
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
const copied = ref(false)

const isEmailValid = computed(() => isValidStrictEmail(email.value))

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      email.value = ''
      touched.value = false
      copied.value = false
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

let copiedTimer: ReturnType<typeof setTimeout> | null = null

async function copyUrl() {
  if (!props.createdInvitation?.inviteUrl) return
  try {
    await navigator.clipboard.writeText(props.createdInvitation.inviteUrl)
    copied.value = true
    // Повторное нажатие перезапускает таймер, иначе сброс приходит раньше времени
    if (copiedTimer) clearTimeout(copiedTimer)
    copiedTimer = setTimeout(() => {
      copied.value = false
      copiedTimer = null
    }, 2500)
  } catch {
    // Игнорируем отказ буфера обмена
  }
}

</script>

<template>
  <v-dialog
    :model-value="modelValue"
    max-width="480"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <UiKitDialogFrame :ui-kit="uiKitDemo" variant="form" class="bg-surface rounded-xl border" :style="uiKitDemo ? { '--ui-kit-field-fill': 'var(--ui-kit-field-fill-light)' } : undefined">
      <!-- Шаг 2: Приглашение создано -->
      <template v-if="createdInvitation">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-2">
          <v-icon icon="mdi-check-circle-outline" color="success" size="22" />
          <span>{{ t('team.inviteCreatedTitle') }}</span>
        </v-card-title>

        <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-2">
          <div class="text-body-2">{{ t('team.inviteLinkLabel') }}</div>

          <div class="d-flex ga-2">
            <div class="link-box flex-grow-1 d-flex align-center rounded-lg px-3">
              <input
                :value="createdInvitation.inviteUrl"
                type="text"
                readonly
                class="link-input"
                @focus="($event.target as HTMLInputElement).select()"
              />
            </div>
            <v-btn
              variant="outlined"
              class="copy-btn flex-shrink-0 rounded-lg"
              :title="copied ? t('team.copied') : t('team.copyLink')"
              :icon="copied ? 'mdi-check' : 'mdi-content-copy'"
              @click="copyUrl"
            />
          </div>

          <div class="text-caption text-medium-emphasis">
            {{ t('team.inviteExpiresAt', { date: dayjs(createdInvitation.expiresAt).format('D MMMM YYYY, HH:mm') }) }}
          </div>
        </v-card-text>

        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer />
          <v-btn
            color="primary"
            variant="flat"
            :class="['text-none', uiKitDemo ? 'ui-kit-primary-action' : 'font-weight-bold px-5 rounded-lg']"
            @click="emit('update:modelValue', false)"
          >
            {{ t('common.close') }}
          </v-btn>
        </v-card-actions>
      </template>

      <!-- Шаг 1: Форма ввода email -->
      <template v-else>
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          {{ t('team.inviteTitle') }}
        </v-card-title>

        <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-3">
          <div>
            <label :class="['d-block mb-1', uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">
              {{ t('team.userEmailLabel') }}
            </label>
            <v-text-field
              v-if="uiKitDemo"
              v-model="email"
              class="ui-kit-report-field"
              density="compact"
              variant="outlined"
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
            <input
              v-else
              v-model="email"
              type="email"
              placeholder="colleague@example.com"
              class="custom-input"
              :class="{ 'is-invalid': touched && !isEmailValid }"
              autofocus
              @input="emit('clear-error')"
              @blur="touched = true"
              @keyup.enter="handleSubmit"
            />
            <div v-if="!uiKitDemo && touched && !isEmailValid" class="text-error text-caption mt-1">
              {{ t('auth.invalidEmail') }}
            </div>
          </div>

          <div v-if="error" class="text-error text-caption">
            {{ error }}
          </div>
        </v-card-text>

        <v-card-actions :class="['px-5 pb-5 pt-3', uiKitDemo ? 'ui-kit-client-dialog-actions ui-kit-balanced-form-actions' : 'd-flex justify-end']">
          <v-spacer v-if="!uiKitDemo" />
          <v-btn
            :variant="uiKitDemo ? 'outlined' : 'text'"
            :class="['text-none', uiKitDemo ? 'ui-kit-outlined-action ui-kit-confirm-cancel' : undefined]"
            :disabled="loading"
            @click="emit('update:modelValue', false)"
          >
            {{ t('team.cancel') }}
          </v-btn>
          <v-btn
            color="primary"
            variant="flat"
            :class="['text-none', uiKitDemo ? 'ui-kit-primary-action ui-kit-confirm-action' : 'font-weight-bold px-4 rounded-lg']"
            :loading="loading"
            :disabled="!email.trim() || (touched && !isEmailValid)"
            @click="handleSubmit"
          >
            {{ t('team.createInviteBtn') }}
          </v-btn>
        </v-card-actions>
      </template>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.custom-input {
  width: 100%;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--ui-kit-primary);
}

.custom-input.is-invalid {
  border-color: #ef4444;
}

.link-box {
  height: 44px;
  min-width: 0;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--ui-kit-border);
}

.copy-btn {
  width: 44px;
  height: 44px;
}

.link-input {
  width: 100%;
  background: transparent;
  border: none;
  outline: none;
  color: var(--ui-kit-text-primary);
  font-family: var(--v-font-body);
  font-size: 0.85rem;
  text-overflow: ellipsis;
}

.text-error {
  color: #ef4444 !important;
}
</style>
