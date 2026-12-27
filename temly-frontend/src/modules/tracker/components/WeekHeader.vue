<script setup lang="ts">
import BaseButton from '@/common/components/BaseButton.vue'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDurationClock } from '@/modules/tracker/utils/history'

const { t } = useI18n()

const props = defineProps<{
  weekLabel: string
  totalDuration: number
  isCurrentWeek: boolean
}>()

const emit = defineEmits<{
  (e: 'prev-week'): void
  (e: 'next-week'): void
  (e: 'this-week'): void
}>()

const formattedWeekTotal = computed(() => formatDurationClock(props.totalDuration))
</script>

<template>
  <v-card variant="flat" class="week-header-card pa-3 px-4 rounded-lg d-flex align-center justify-space-between flex-wrap ga-3">
    <div class="d-flex align-center ga-2">
      <v-tooltip :text="t('tracker.prevWeek')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-chevron-left" :aria-label="t('tracker.prevWeek')" @click="emit('prev-week')" /></template></v-tooltip>
      <span class="week-range-label px-2">{{ weekLabel }}</span>
      <v-tooltip :text="t('tracker.nextWeek')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-chevron-right" :aria-label="t('tracker.nextWeek')" @click="emit('next-week')" /></template></v-tooltip>
      <BaseButton v-if="!isCurrentWeek" kind="outlined" size="small" prepend-icon="mdi-calendar-outline" class="ml-2 week-current" @click="emit('this-week')">
        {{ t('tracker.goToCurrentWeek') }}
      </BaseButton>
    </div>
    <div class="d-flex align-center ga-2">
      <span class="week-total-label">{{ t('tracker.weekTotal') }}</span>
      <span class="week-total-value">{{ formattedWeekTotal }}</span>
    </div>
  </v-card>
</template>

<style scoped>
.week-header-card { background: var(--surface); border: 1px solid var(--border); }
.week-current.v-btn--size-small {
  height: 32px;
  min-height: 32px;
  padding-inline: var(--space-3);
  border-radius: var(--radius-control);
  font-size: var(--type-secondary-size);
}
.week-range-label { color: var(--text-primary); font-size: var(--type-card-size); font-weight: 600; }
.week-total-label { color: var(--text-secondary); font-size: var(--type-control-size); }
.week-total-value { color: var(--primary); font-family: var(--v-font-body); font-size: var(--type-section-size); font-weight: 600; font-variant-numeric: tabular-nums; }
</style>
