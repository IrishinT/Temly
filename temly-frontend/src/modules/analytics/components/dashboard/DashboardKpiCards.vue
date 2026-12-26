<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { hexToRgba } from '@/common/utils/colors'
import { UI_KIT_CHART_ACCENTS, UI_KIT_CHART_TEXT_PRIMARY } from '@/modules/ui-kit/uiKitChartTokens'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { DashboardSummaryDto } from '../../types'

withDefaults(defineProps<{ summary: DashboardSummaryDto; uiKitDemo?: boolean }>(), { uiKitDemo: false })
const { t } = useI18n()
</script>

<template>
  <v-row class="mb-4">
    <!-- 1. Всего времени -->
    <v-col cols="12" sm="6">
      <v-card :class="['kpi-card pa-4 rounded-xl border d-flex align-center ga-4', uiKitDemo && 'ui-kit-kpi-card']" elevation="0">
        <v-avatar :color="uiKitDemo ? hexToRgba(UI_KIT_CHART_ACCENTS.total, 0.14) : 'var(--ui-kit-selection-bg)'" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-timer-outline" :color="uiKitDemo ? UI_KIT_CHART_ACCENTS.total : 'primary'" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.totalTime') }}
          </div>
          <div :class="['font-weight-bold text-truncate kpi-value', uiKitDemo ? 'ui-type-kpi' : 'text-h5']" :style="uiKitDemo ? { color: UI_KIT_CHART_TEXT_PRIMARY } : undefined">
            {{ formatSummaryDuration(summary.totalSeconds) }}
          </div>
        </div>
      </v-card>
    </v-col>

    <!-- 2. В среднем за день -->
    <v-col cols="12" sm="6">
      <v-card :class="['kpi-card pa-4 rounded-xl border d-flex align-center ga-4', uiKitDemo && 'ui-kit-kpi-card']" elevation="0">
        <v-avatar :color="uiKitDemo ? hexToRgba(UI_KIT_CHART_ACCENTS.average, 0.14) : 'rgba(245, 158, 11, 0.15)'" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-chart-bell-curve-cumulative" :color="uiKitDemo ? UI_KIT_CHART_ACCENTS.average : '#f59e0b'" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.avgDaily') }}
          </div>
          <div :class="['font-weight-bold text-truncate kpi-value', uiKitDemo ? 'ui-type-kpi' : 'text-h5']" :style="uiKitDemo ? { color: UI_KIT_CHART_TEXT_PRIMARY } : undefined">
            {{ formatSummaryDuration(summary.averageSecondsPerActiveDay) }}
          </div>
        </div>
      </v-card>
    </v-col>
  </v-row>
</template>

<style scoped>
.kpi-card { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; transition: border-color 0.2s ease; }
.kpi-card:hover { border-color: rgba(255, 255, 255, 0.3) !important; }
.kpi-value { color: var(--ui-kit-text-primary); font-family: var(--v-font-body); letter-spacing: 0.02em; }
</style>
