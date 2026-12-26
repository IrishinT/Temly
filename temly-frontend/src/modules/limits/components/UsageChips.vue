<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { UsageItem } from '../types'
import { isUsageFull, usagePercent } from '../composables/useWorkspaceUsage'

const props = defineProps<{
  items: { label: string; item?: UsageItem }[]
  warningAt?: number
}>()

const { t } = useI18n()

// Показываем только лимиты, которые заданы; данных ещё нет или лимит -1 — шкалу не выводим
const visibleItems = computed(() =>
  props.items.filter((entry): entry is { label: string; item: UsageItem } => !!entry.item && entry.item.limit >= 0)
)

function usageTone(item: UsageItem): 'primary' | 'warning' | 'error' {
  if (isUsageFull(item)) return 'error'
  return props.warningAt !== undefined && usagePercent(item) >= props.warningAt ? 'warning' : 'primary'
}

function usageValueClass(item: UsageItem): string {
  const tone = usageTone(item)
  if (props.warningAt !== undefined) return tone === 'primary' ? 'text-high-emphasis' : ''
  return tone === 'error' ? 'text-error' : 'text-high-emphasis'
}

function usageValueStyle(item: UsageItem): { color: string } | undefined {
  if (props.warningAt === undefined) return undefined
  const tone = usageTone(item)
  if (tone === 'warning') return { color: 'var(--ui-kit-semantic-warning)' }
  if (tone === 'error') return { color: 'var(--ui-kit-semantic-danger)' }
  return undefined
}

function usageProgressColor(item: UsageItem): string {
  const tone = usageTone(item)
  if (props.warningAt === undefined || tone === 'primary') return tone
  return tone === 'warning' ? 'semantic-warning' : 'semantic-danger'
}
</script>

<template>
  <v-card v-if="visibleItems.length" class="usage-card rounded-xl border pa-4" elevation="0">
    <div class="d-flex flex-wrap ga-6">
      <div v-for="entry in visibleItems" :key="entry.label" class="usage-meter">
        <div class="d-flex justify-space-between align-baseline ga-3 mb-2">
          <span class="text-body-2 text-medium-emphasis">{{ entry.label }}</span>
          <span class="text-body-2 font-weight-bold" :class="usageValueClass(entry.item)" :style="usageValueStyle(entry.item)">
            {{ t('settings.limitsOf', { used: entry.item.used ?? 0, limit: entry.item.limit }) }}
          </span>
        </div>
        <v-progress-linear
          :model-value="usagePercent(entry.item)"
          :color="usageProgressColor(entry.item)"
          bg-color="primary"
          bg-opacity="0.15"
          rounded
          height="4"
        />
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.usage-card { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; }

.usage-meter {
  flex: 1 1 180px;
  max-width: 280px;
  min-width: 160px;
}
</style>
