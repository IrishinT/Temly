<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDurationClock } from '@/modules/tracker/utils/history'

const props = defineProps<{
  totalSeconds: number
  entriesCount: number
  isExporting?: boolean
}>()

const emit = defineEmits<{
  (e: 'expand-all'): void
  (e: 'collapse-all'): void
  (e: 'export'): void
}>()

const { t } = useI18n()
const formattedTotal = computed(() => formatDurationClock(props.totalSeconds))
</script>

<template>
  <div class="d-flex align-center justify-space-between flex-wrap ga-3 mb-4">
    <!-- Суммарные показатели -->
    <div class="d-flex align-center flex-wrap ga-3">
      <!-- Общее время -->
      <div class="summary-badge d-flex align-center ga-2 px-3 py-2 rounded-lg border bg-surface">
        <span class="text-caption text-medium-emphasis text-uppercase font-weight-medium">
          {{ t('reports.summary.totalTime') }}:
        </span>
        <span class="text-h6 font-weight-bold total-time-text">{{ formattedTotal }}</span>
      </div>

      <!-- Количество записей -->
      <div class="summary-badge d-flex align-center ga-2 px-3 py-2 rounded-lg border bg-surface">
        <span class="text-caption text-medium-emphasis text-uppercase font-weight-medium">
          {{ t('reports.summary.totalEntries') }}:
        </span>
        <span class="text-body-1 font-weight-bold text-h">{{ entriesCount }}</span>
      </div>
    </div>

    <!-- Действия (Свернуть/Развернуть + Экспорт в Excel) -->
    <div class="d-flex align-center flex-wrap ga-2">
      <v-btn
        variant="text"
        size="small"
        prepend-icon="mdi-unfold-more-horizontal"
        color="medium-emphasis"
        class="text-none font-weight-medium"
        @click="emit('expand-all')"
      >
        {{ t('reports.summary.expandAll') }}
      </v-btn>

      <v-btn
        variant="text"
        size="small"
        prepend-icon="mdi-unfold-less-horizontal"
        color="medium-emphasis"
        class="text-none font-weight-medium"
        @click="emit('collapse-all')"
      >
        {{ t('reports.summary.collapseAll') }}
      </v-btn>

      <!-- Кнопка Экспорта в Excel -->
      <v-btn
        color="#22c55e"
        variant="tonal"
        size="small"
        prepend-icon="mdi-file-excel-outline"
        class="text-none font-weight-bold ml-2 rounded-lg export-btn"
        :loading="isExporting"
        @click="emit('export')"
      >
        {{ t('reports.export.button') }}
      </v-btn>
    </div>
  </div>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}

.summary-badge {
  border-color: var(--border) !important;
}

.total-time-text {
  font-family: var(--mono);
  color: var(--accent) !important;
}

.text-h {
  color: var(--text-h);
}

.export-btn {
  letter-spacing: 0.02em;
}
</style>