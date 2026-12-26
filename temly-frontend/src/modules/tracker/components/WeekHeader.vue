<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDurationClock } from '@/modules/tracker/utils/history'

const { t } = useI18n()

const props = defineProps<{
  weekLabel: string
  totalDuration: number
  isCurrentWeek: boolean
  uiKitDemo?: boolean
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
    <!-- Навигация по неделям -->
    <div class="d-flex align-center ga-2">
      <v-btn
        icon="mdi-chevron-left"
        size="small"
        :variant="props.uiKitDemo ? 'text' : 'tonal'"
        :color="props.uiKitDemo ? undefined : 'var(--text-h)'"
        :class="props.uiKitDemo ? 'ui-kit-ghost-action ui-kit-compact-action' : undefined"
        @click="emit('prev-week')"
      />

      <span class="week-range-label px-2 font-weight-bold">{{ weekLabel }}</span>

      <v-btn
        icon="mdi-chevron-right"
        size="small"
        :variant="props.uiKitDemo ? 'text' : 'tonal'"
        :color="props.uiKitDemo ? undefined : 'var(--text-h)'"
        :class="props.uiKitDemo ? 'ui-kit-ghost-action ui-kit-compact-action' : undefined"
        @click="emit('next-week')"
      />

      <v-btn
        v-if="!isCurrentWeek"
        size="small"
        :prepend-icon="props.uiKitDemo ? 'mdi-calendar-outline' : undefined"
        :variant="props.uiKitDemo ? 'outlined' : 'tonal'"
        :color="props.uiKitDemo ? undefined : 'var(--accent)'"
        :class="['ml-2 text-none', props.uiKitDemo ? 'ui-kit-outlined-action ui-kit-week-current-action' : 'font-weight-bold']"
        @click="emit('this-week')"
      >
        {{ t(props.uiKitDemo ? 'tracker.goToCurrentWeek' : 'tracker.thisWeek') }}
      </v-btn>
    </div>

    <!-- Общее время за неделю -->
    <div class="d-flex align-center ga-2">
      <span :class="props.uiKitDemo ? 'week-total-label' : 'text-body-2 text-medium-emphasis'">{{ t('tracker.weekTotal') }}</span>
      <span v-if="props.uiKitDemo" class="week-total-value">{{ formattedWeekTotal }}</span>
      <v-chip
        v-else
        variant="flat"
        color="var(--card-bg)"
        class="font-weight-bold total-time-chip"
        size="large"
      >
        {{ formattedWeekTotal }}
      </v-chip>
    </div>
  </v-card>
</template>

<style scoped>
.week-header-card {
  background: var(--code-bg) !important;
  border: 1px solid var(--border);
}

.week-range-label {
  font-size: 1rem;
  color: var(--text-h);
}

.total-time-chip {
  font-family: var(--mono);
  font-size: 1.1rem !important;
  color: var(--accent) !important;
  border: 1px solid var(--border);
}
</style>
