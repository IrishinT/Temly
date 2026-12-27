<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import FormControls from '@/common/components/FormControls.vue'

const props = defineProps<{
  modelValue: boolean
  title: string
  inviteUrl: string
  expiresAt: string
}>()

const emit = defineEmits<{ close: [] }>()

const { t } = useI18n()
const copied = ref(false)
let copiedTimer: ReturnType<typeof setTimeout> | null = null

watch(() => props.modelValue, () => {
  copied.value = false
  if (copiedTimer) clearTimeout(copiedTimer)
  copiedTimer = null
})

onBeforeUnmount(() => {
  if (copiedTimer) clearTimeout(copiedTimer)
})

async function copyUrl() {
  try {
    await navigator.clipboard.writeText(props.inviteUrl)
    copied.value = true
    if (copiedTimer) clearTimeout(copiedTimer)
    copiedTimer = setTimeout(() => {
      copied.value = false
      copiedTimer = null
    }, 2500)
  } catch {
    // Буфер обмена может быть недоступен в текущем контексте браузера.
  }
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="480" @update:model-value="emit('close')">
    <DialogFrame variant="form" class="bg-surface rounded-xl border pa-1">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-2">
        <v-icon icon="mdi-check-circle-outline" color="success" size="22" />
        <span>{{ title }}</span>
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-2">
        <div class="text-body-2">{{ t('team.inviteLinkLabel') }}</div>

        <div class="d-flex align-center ga-2">
          <FormControls fill="dark" typography="control" class="flex-grow-1">
            <v-text-field
              :model-value="inviteUrl"
              readonly
              hide-details
              @focus="$event.target && ($event.target as HTMLInputElement).select()"
            />
          </FormControls>
          <BaseButton
            kind="outlined"
            compact
            :icon="copied ? 'mdi-check' : 'mdi-content-copy'"
            :title="copied ? t('team.copied') : t('team.copyLink')"
            :aria-label="copied ? t('team.copied') : t('team.copyLink')"
            @click="copyUrl"
          />
        </div>

        <div class="text-caption text-medium-emphasis">
          {{ t('team.inviteExpiresAt', { date: dayjs(expiresAt).format('D MMMM YYYY, HH:mm') }) }}
        </div>
      </v-card-text>

      <DialogActions layout="form" class="px-5 pb-5 pt-3">
        <BaseButton kind="primary" intent="confirm" @click="emit('close')">
          {{ t('common.close') }}
        </BaseButton>
      </DialogActions>
    </DialogFrame>
  </v-dialog>
</template>
