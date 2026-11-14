<script setup lang="ts">
import { useNotificationStore } from '@/common/stores/notification'

const notify = useNotificationStore()
</script>

<template>
  <v-snackbar
    v-model="notify.isOpen"
    :color="notify.color"
    :timeout="notify.timeout"
    location="bottom right"
    elevation="6"
    class="mb-2 mr-2"
  >
    <div class="d-flex align-center ga-2">
      <v-icon
        :icon="notify.color === 'error' ? 'mdi-alert-circle-outline' : 'mdi-check-circle-outline'"
        size="22"
      />
      <span class="text-body-2 font-weight-medium">{{ notify.message }}</span>
    </div>

    <template #actions>
      <v-btn
        variant="text"
        icon="mdi-close"
        size="small"
        @click="notify.isOpen = false"
      />
    </template>
  </v-snackbar>
</template>
