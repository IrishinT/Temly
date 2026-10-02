<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { VueDatePicker } from '@vuepic/vue-datepicker'
import '@vuepic/vue-datepicker/dist/main.css'
import { currentDateLocale } from '@/common/locales'
import type { DashboardFilterState } from '../types'

const props = defineProps<{ filters: DashboardFilterState }>()
const { t } = useI18n()

const presetGenerators = {
  today: () => [dayjs().startOf('day'), dayjs().endOf('day')],
  yesterday: () => [dayjs().subtract(1, 'day').startOf('day'), dayjs().subtract(1, 'day').endOf('day')],
  thisWeek: () => [dayjs().startOf('isoWeek'), dayjs().endOf('isoWeek')],
  lastWeek: () => [dayjs().subtract(1, 'week').startOf('isoWeek'), dayjs().subtract(1, 'week').endOf('isoWeek')],
  thisMonth: () => [dayjs().startOf('month'), dayjs().endOf('month')],
  lastMonth: () => [dayjs().subtract(1, 'month').startOf('month'), dayjs().subtract(1, 'month').endOf('month')],
  thisYear: () => [dayjs().startOf('year'), dayjs().endOf('year')],
  lastYear: () => [dayjs().subtract(1, 'year').startOf('year'), dayjs().subtract(1, 'year').endOf('year')],
}

const presetsList = computed(() => [
  { title: t('reports.presets.today'), value: 'today' },
  { title: t('reports.presets.yesterday'), value: 'yesterday' },
  { title: t('reports.presets.thisWeek'), value: 'thisWeek' },
  { title: t('reports.presets.lastWeek'), value: 'lastWeek' },
  { title: t('reports.presets.thisMonth'), value: 'thisMonth' },
  { title: t('reports.presets.lastMonth'), value: 'lastMonth' },
  { title: t('reports.presets.thisYear'), value: 'thisYear' },
  { title: t('reports.presets.lastYear'), value: 'lastYear' },
  { title: t('reports.presets.custom'), value: 'custom' },
])

const selectedPreset = computed({
  get() {
    const fromStr = dayjs(props.filters.from).format('YYYY-MM-DD')
    const toStr = dayjs(props.filters.to).format('YYYY-MM-DD')
    for (const [key, getRange] of Object.entries(presetGenerators)) {
      const [start, end] = getRange()
      if (start.format('YYYY-MM-DD') === fromStr && end.format('YYYY-MM-DD') === toStr) return key
    }
    return 'custom'
  },
  set(val) {
    if (val !== 'custom' && presetGenerators[val as keyof typeof presetGenerators]) {
      const [start, end] = presetGenerators[val as keyof typeof presetGenerators]()
      props.filters.from = start.toISOString()
      props.filters.to = end.toISOString()
    }
  }
})

const dateRange = computed({
  get: () => [new Date(props.filters.from), new Date(props.filters.to)],
  set(val: [Date, Date] | null) {
    if (val && val.length === 2) {
      props.filters.from = dayjs(val[0]).startOf('day').toISOString()
      props.filters.to = dayjs(val[1]).endOf('day').toISOString()
    }
  }
})

const formattedDateRange = computed(() => {
  const start = dayjs(props.filters.from).format('DD.MM.YYYY')
  const end = props.filters.to ? dayjs(props.filters.to).format('DD.MM.YYYY') : start
  return `${start} — ${end}`
})
</script>

<template>
  <v-card class="filter-panel pa-4 rounded-xl border mb-6" elevation="0">
    <div class="d-flex flex-wrap align-center ga-3">
      <div class="preset-select">
        <v-select v-model="selectedPreset" :items="presetsList" item-title="title" item-value="value" density="compact" variant="outlined" hide-details prepend-inner-icon="mdi-format-list-bulleted" />
      </div>
      <div class="date-picker-wrapper">
        <VueDatePicker 
          v-model="dateRange" 
          range 
          dark 
          auto-apply 
          :locale="currentDateLocale" 
          :enable-time-picker="false" 
          teleport="body" 
          class="custom-dp"
        >
          <template #trigger>
            <v-text-field :model-value="formattedDateRange" readonly density="compact" variant="outlined" hide-details prepend-inner-icon="mdi-calendar-range" class="pointer-cursor" />
          </template>
        </VueDatePicker>
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.filter-panel { 
  background: var(--code-bg) !important; 
  border-color: var(--border) !important; 
  display: inline-flex;
  align-items: center;
}

.filter-panel :deep(.v-field) { 
  background-color: var(--card-bg) !important; 
  border-radius: 8px; 
  color: var(--text-h); 
  font-size: 0.9rem; 
}

.filter-panel :deep(.v-field__outline) { 
  --v-field-border-opacity: 0.2; 
}

.preset-select { 
  width: 210px; 
  flex-shrink: 0; 
}

.date-picker-wrapper { 
  width: 260px; 
  flex-shrink: 0; 
}

.pointer-cursor :deep(.v-field) { 
  cursor: pointer !important; 
}

.custom-dp {
  --dp-background-color: var(--card-bg);
  --dp-text-color: var(--text-h);
  --dp-border-color: rgba(255, 255, 255, 0.2);
  --dp-border-color-hover: rgba(255, 255, 255, 0.5);
  --dp-primary-color: var(--accent);
  --dp-border-radius: 8px;
  font-family: inherit;
}
</style>