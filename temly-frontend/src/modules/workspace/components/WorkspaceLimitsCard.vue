<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceUsage, isUsageFull, usagePercent } from '@/modules/limits/composables/useWorkspaceUsage'
import type { UsageItem } from '@/modules/limits/types'

const { t } = useI18n()
const { data: usage, error: usageError } = useWorkspaceUsage()

const usageRows = computed(() => {
  if (!usage.value) return []
  return [
    { key: 'clients', label: t('settings.limitsClients'), item: usage.value.clients },
    { key: 'projects', label: t('settings.limitsProjects'), item: usage.value.projects },
    { key: 'tags', label: t('settings.limitsTags'), item: usage.value.tags },
    { key: 'members', label: t('settings.limitsMembers'), item: usage.value.members }
  ]
})

function formatUsage(item: UsageItem) {
  if (item.limit < 0) return t('settings.limitsUnlimited')
  return t('settings.limitsOf', { used: item.used ?? 0, limit: item.limit })
}
</script>

<template>
  <v-card class="bg-surface rounded-xl border pa-6 h-100" elevation="0">
    <h3 class="text-h6 font-weight-bold mb-2">{{ t('settings.limitsTitle') }}</h3>
    <p class="text-caption text-medium-emphasis mb-4">{{ t('settings.limitsDesc') }}</p>
    <v-divider class="mb-5"></v-divider>

    <p v-if="usageError" class="text-body-2 text-error mb-0">{{ t('settings.limitsLoadError') }}</p>
    <div v-else-if="usage" class="d-flex flex-column ga-5">
      <div v-for="row in usageRows" :key="row.key">
        <div class="d-flex justify-space-between ga-4 mb-2">
          <span class="text-body-2">{{ row.label }}</span>
          <span class="text-body-2 font-weight-bold">{{ formatUsage(row.item) }}</span>
        </div>
        <v-progress-linear
          v-if="row.item.limit >= 0"
          :model-value="usagePercent(row.item)"
          :color="isUsageFull(row.item) ? 'error' : 'primary'"
          bg-color="primary"
          bg-opacity="0.15"
          rounded
          height="6"
        />
      </div>
    </div>
    <v-progress-circular v-else indeterminate size="20" color="primary" />
  </v-card>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}
</style>
