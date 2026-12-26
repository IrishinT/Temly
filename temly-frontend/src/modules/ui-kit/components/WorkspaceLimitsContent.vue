<script setup lang="ts">
import UsageChips from '@/modules/limits/components/UsageChips.vue'
import type { WorkspaceLimitItem } from '../workspaceUiKitTypes'

defineProps<{
  state: 'content' | 'loading' | 'error'
  items: WorkspaceLimitItem[]
  overallUsage: number
}>()
</script>

<template>
  <UsageChips v-if="state === 'content'" :warning-at="80" :items="items" />
  <v-progress-linear v-if="state === 'content'" class="mt-4" :model-value="overallUsage" color="semantic-warning" bg-color="primary" bg-opacity="0.15" rounded height="6" />
  <div v-else-if="state === 'loading'" class="ui-kit-team-skeleton">
    <v-card class="bg-surface border rounded-xl pa-4" elevation="0">
      <div class="d-flex flex-wrap ga-6">
        <div v-for="item in 3" :key="item" class="workspace-limits-skeleton-item flex-grow-1">
          <div class="d-flex justify-space-between align-baseline ga-3 mb-2">
            <v-skeleton-loader type="text" width="84" height="16" />
            <v-skeleton-loader type="text" width="48" height="16" />
          </div>
          <v-skeleton-loader type="text" width="100%" height="4" />
        </div>
      </div>
    </v-card>
    <v-skeleton-loader type="text" width="100%" height="6" class="mt-4" />
  </div>
  <v-alert v-else type="warning" variant="tonal" class="mt-3">Не удалось загрузить лимиты пространства.</v-alert>
</template>
