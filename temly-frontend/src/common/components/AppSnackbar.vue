<script setup lang="ts">
import { VSnackbarQueue } from 'vuetify/components'
import { useNotificationStore } from '@/common/stores/notification'

const notify = useNotificationStore()
const notificationIcons = {
  info: 'mdi-information-outline',
  success: 'mdi-check-circle-outline',
  warning: 'mdi-alert-outline',
  error: 'mdi-alert-circle-outline'
} as const
</script>

<template>
  <VSnackbarQueue
    :model-value="notify.queue"
    :total-visible="3"
    :gap="8"
    display-strategy="hold"
    location="bottom right"
    elevation="6"
    @update:model-value="notify.updateQueue"
  >
    <template #text="{ item }">
      <div class="d-flex align-center ga-2" :class="`ui-kit-notification-${item.color}`">
        <v-icon :icon="notificationIcons[item.color]" size="22" />
        <span class="text-body-2 font-weight-medium">{{ item.message }}</span>
      </div>
    </template>

    <template #actions="{ props }">
      <v-btn
        variant="text"
        icon="mdi-close"
        size="small"
        @click="props.onClick"
      />
    </template>
  </VSnackbarQueue>
</template>
