<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceUsage } from '@/modules/limits/composables/useWorkspaceUsage'
import WorkspaceLimitsContent from './WorkspaceLimitsContent.vue'

const { t } = useI18n()
const { data: usage, error: usageError, isPending } = useWorkspaceUsage()

const usageRows = computed(() => {
  if (!usage.value) return []
  return [
    { key: 'clients', label: t('settings.limitsClients'), item: usage.value.clients },
    { key: 'projects', label: t('settings.limitsProjects'), item: usage.value.projects },
    { key: 'tags', label: t('settings.limitsTags'), item: usage.value.tags },
    { key: 'members', label: t('settings.limitsMembers'), item: usage.value.members }
  ]
})

</script>

<template>
  <v-card class="bg-surface rounded-xl border pa-6 h-100" elevation="0">
    <h3 class="text-h6 font-weight-bold mb-2">{{ t('settings.limitsTitle') }}</h3>
    <p class="text-caption text-medium-emphasis mb-4">{{ t('settings.limitsDesc') }}</p>
    <v-divider class="mb-5" />
    <WorkspaceLimitsContent
      :state="usageError ? 'error' : isPending ? 'loading' : 'content'"
      :items="usageRows.map(({ label, item }) => ({ label, item }))"
    />
  </v-card>
</template>
