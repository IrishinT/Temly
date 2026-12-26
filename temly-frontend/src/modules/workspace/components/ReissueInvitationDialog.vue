<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import dayjs from 'dayjs'
import type { InvitationResponse, ReissueInvitationResponse } from '@/modules/workspace/types'

const props = defineProps<{
  target: InvitationResponse | null
  loading: boolean
  result: ReissueInvitationResponse | null
  uiKitDemo?: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'confirm', id: number): void
}>()

const { t } = useI18n()
const copied = ref(false)

watch(
  () => props.target,
  () => {
    copied.value = false
  }
)

let copiedTimer: ReturnType<typeof setTimeout> | null = null

async function copyUrl() {
  if (!props.result?.inviteUrl) return
  try {
    await navigator.clipboard.writeText(props.result.inviteUrl)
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
  <v-dialog :model-value="!!target" max-width="480" @update:model-value="emit('close')">
    <UiKitDialogFrame :ui-kit="uiKitDemo" :variant="uiKitDemo && !result ? 'warning' : 'form'" class="bg-surface rounded-xl border pa-1">
      <template v-if="result">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-2">
          <v-icon icon="mdi-check-circle-outline" color="success" size="22" />
          <span>{{ t('team.reissueSuccessTitle') }}</span>
        </v-card-title>

        <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-2">
          <div class="text-body-2">{{ t('team.inviteLinkLabel') }}</div>

          <div class="d-flex ga-2">
            <div class="link-box flex-grow-1 d-flex align-center rounded-lg px-3">
              <input
                :value="result.inviteUrl"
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
            {{ t('team.inviteExpiresAt', { date: dayjs(result.expiresAt).format('D MMMM YYYY, HH:mm') }) }}
          </div>
        </v-card-text>

        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer />
          <v-btn
            color="primary"
            variant="flat"
            :class="['text-none', uiKitDemo ? 'ui-kit-primary-action' : 'font-weight-bold px-5 rounded-lg']"
            @click="emit('close')"
          >
            {{ t('common.close') }}
          </v-btn>
        </v-card-actions>
      </template>

      <template v-else>
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          {{ t('team.reissueTitle') }}
        </v-card-title>

        <v-card-text class="px-5 text-medium-emphasis">
          <i18n-t keypath="team.reissueDesc" tag="span">
            <template #email>
              <b class="text-h">{{ target?.email }}</b>
            </template>
          </i18n-t>
        </v-card-text>

        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer v-if="!uiKitDemo" />
          <v-btn :variant="uiKitDemo ? 'tonal' : 'text'" :class="['text-none', uiKitDemo ? 'ui-kit-confirm-cancel ui-kit-secondary-action ui-kit-secondary-neutral' : undefined]" :disabled="loading" @click="emit('close')">
            {{ t('team.cancel') }}
          </v-btn>
          <v-btn
            variant="flat"
            :class="['text-none', uiKitDemo ? 'ui-kit-confirm-action ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-warning' : 'font-weight-bold px-4 rounded-lg']"
            :loading="loading"
            @click="target && emit('confirm', target.id)"
          >
            {{ t('team.reissueConfirmBtn') }}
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
.text-h {
  color: var(--ui-kit-text-primary);
}
.link-box {
  height: 44px;
  min-width: 0;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--ui-kit-border);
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
.copy-btn {
  width: 44px;
  height: 44px;
}
</style>
