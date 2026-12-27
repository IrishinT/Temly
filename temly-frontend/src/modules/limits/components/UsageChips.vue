<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { UsageItem } from '../types'
import { isUsageFull, usagePercent } from '../composables/useWorkspaceUsage'

const props = defineProps<{
  items: { label: string; item?: UsageItem }[]
  warningAt?: number
  layout?: 'inline' | 'grid'
}>()

const { t } = useI18n()

// Для limit -1 показываем счётчик без шкалы заполнения.
const visibleItems = computed(() =>
  props.items.filter((entry): entry is { label: string; item: UsageItem } => !!entry.item)
)

function usageTone(item: UsageItem): 'primary' | 'warning' | 'error' {
  if (item.limit < 0) return 'primary'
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
  if (tone === 'warning') return { color: 'var(--semantic-warning)' }
  if (tone === 'error') return { color: 'var(--semantic-danger)' }
  return undefined
}

function usageProgressColor(item: UsageItem): string {
  const tone = usageTone(item)
  if (props.warningAt === undefined || tone === 'primary') return tone
  return tone === 'warning' ? 'semantic-warning' : 'semantic-danger'
}

function usageText(item: UsageItem): string {
  return item.used === null ? '—' : t('settings.limitsOf', { used: item.used, limit: item.limit })
}
</script>

<template>
  <v-card v-if="visibleItems.length" class="usage-card rounded-xl border pa-4" elevation="0">
    <div class="usage-list" :class="`usage-list--${props.layout ?? 'inline'}`">
      <div v-for="entry in visibleItems" :key="entry.label" class="usage-meter">
        <div class="usage-meter__heading">
          <span class="usage-meter__label text-body-2 text-medium-emphasis">{{ entry.label }}</span>
          <span v-if="entry.item.limit < 0" class="usage-meter__value d-inline-flex align-center ga-1 text-body-2 font-weight-bold" :class="usageValueClass(entry.item)" :style="usageValueStyle(entry.item)">
            <span v-if="entry.item.used !== null">{{ entry.item.used }}</span>
            <v-tooltip :text="t('settings.limitsUnlimited')" content-class="edited-tooltip">
              <template #activator="{ props: tooltipProps }">
                <span v-bind="tooltipProps" class="usage-meter__unlimited text-medium-emphasis" role="img" :aria-label="t('settings.limitsUnlimited')">
                  <v-icon icon="mdi-infinity" size="18" />
                </span>
              </template>
            </v-tooltip>
          </span>
          <span v-else class="usage-meter__value text-body-2 font-weight-bold" :class="usageValueClass(entry.item)" :style="usageValueStyle(entry.item)">
            {{ usageText(entry.item) }}
          </span>
        </div>
        <v-progress-linear
          v-if="entry.item.limit >= 0 && entry.item.used !== null"
          class="usage-meter__progress"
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
.usage-card { background: var(--surface) !important; border-color: var(--border) !important; }

.usage-list--inline {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-6);
}

.usage-list--grid {
  display: grid;
  align-items: start;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-6);
}

.usage-meter { min-width: 0; }
.usage-list--inline .usage-meter { flex: 0 1 auto; }
.usage-list--grid .usage-meter { display: grid; grid-template-columns: minmax(0, 1fr) auto; column-gap: var(--space-2); }
.usage-meter__heading { display: flex; align-items: baseline; gap: var(--space-2); min-width: 0; }
.usage-list--grid .usage-meter__heading { display: contents; }
.usage-list--grid .usage-meter__label { min-width: 0; }
.usage-list--grid .usage-meter__value { justify-self: end; }
.usage-meter__value { white-space: nowrap; }
.usage-meter__unlimited { display: inline-flex; align-items: center; cursor: help; }
.usage-meter__progress { grid-column: 1 / -1; }
.usage-list--inline .usage-meter__progress { margin-top: var(--space-2); }
.usage-list--grid .usage-meter__progress { margin-top: var(--space-2); }
</style>
