<script setup lang="ts">
import { computed } from 'vue'
import { VSnackbarQueue } from 'vuetify/components'
import { useI18n } from 'vue-i18n'
import { useNotificationStore } from '@/common/stores/notification'

const { t } = useI18n()
const notify = useNotificationStore()
const items = computed(() => notify.queue.map(item => ({
  ...item,
  class: `app-snackbar app-snackbar--${item.color}`
})))
const notificationIcons = {
  info: 'mdi-information-outline',
  success: 'mdi-check-circle-outline',
  warning: 'mdi-alert-outline',
  error: 'mdi-alert-circle-outline'
} as const
</script>

<template>
  <VSnackbarQueue
    :model-value="items"
    :total-visible="3"
    :gap="8"
    display-strategy="hold"
    location="bottom right"
    elevation="6"
    @update:model-value="notify.updateQueue"
  >
    <template #text="{ item }">
      <div class="d-flex align-center ga-2">
        <v-icon :icon="notificationIcons[item.color]" size="22" />
        <span class="text-body-2 font-weight-medium">{{ item.message }}</span>
      </div>
    </template>

    <template #actions="{ props }">
      <v-tooltip :text="t('common.close')">
        <template #activator="{ props: tooltipProps }">
          <v-btn v-bind="tooltipProps" variant="text" icon="mdi-close" size="small" :aria-label="t('common.close')" @click="props.onClick" />
        </template>
      </v-tooltip>
    </template>
  </VSnackbarQueue>
</template>

<style scoped>
:global(.app-snackbar--info) { --snackbar-accent: var(--primary); }
:global(.app-snackbar--success) { --snackbar-accent: var(--semantic-success); }
:global(.app-snackbar--warning) { --snackbar-accent: var(--semantic-warning); }
:global(.app-snackbar--error) { --snackbar-accent: var(--semantic-danger); }

:global(.app-snackbar .v-snackbar__wrapper) {
  border: 1px solid color-mix(in srgb, var(--snackbar-accent) var(--notification-border-mix), var(--border)) !important;
  border-inline-start: 3px solid var(--snackbar-accent) !important;
  border-radius: var(--notification-radius) !important;
  background: color-mix(in srgb, var(--snackbar-accent) var(--notification-tint), var(--surface-elevated)) !important;
  color: var(--text-primary) !important;
  box-shadow: var(--notification-shadow);
}

:global(.app-snackbar .v-snackbar__content) {
  color: var(--text-primary);
  font-size: var(--type-control-size);
  font-weight: 500;
  line-height: 1.45;
}

:global(.app-snackbar .v-snackbar__content .v-icon) { color: var(--snackbar-accent); }
:global(.app-snackbar .v-snackbar__actions .v-btn) { color: var(--text-secondary) !important; }
</style>
