<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { hexToRgba } from '@/common/utils/colors'
import { CHART_ACCENTS } from '@/common/ui/chartTokens'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { DashboardSummaryDto } from '../../types'

defineProps<{ summary: DashboardSummaryDto }>()
const { t } = useI18n()
</script>

<template>
  <v-row class="mb-4">
    <!-- 1. Всего времени -->
    <v-col cols="12" sm="6">
      <v-card class="kpi-card pa-4 rounded-xl border d-flex align-center ga-4" elevation="0">
        <v-avatar :color="hexToRgba(CHART_ACCENTS.total, 0.14)" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-timer-outline" :color="CHART_ACCENTS.total" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.totalTime') }}
          </div>
          <div class="text-truncate kpi-value ui-type-kpi">
            {{ formatSummaryDuration(summary.totalSeconds) }}
          </div>
        </div>
      </v-card>
    </v-col>

    <!-- 2. В среднем за день -->
    <v-col cols="12" sm="6">
      <v-card class="kpi-card pa-4 rounded-xl border d-flex align-center ga-4" elevation="0">
        <v-avatar :color="hexToRgba(CHART_ACCENTS.average, 0.14)" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-chart-bell-curve-cumulative" :color="CHART_ACCENTS.average" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.avgDaily') }}
          </div>
          <div class="text-truncate kpi-value ui-type-kpi">
            {{ formatSummaryDuration(summary.averageSecondsPerActiveDay) }}
          </div>
        </div>
      </v-card>
    </v-col>
  </v-row>
</template>

<style scoped>
.kpi-card:hover { border-color: var(--control-border); }
.kpi-value { color: var(--text-primary); }
</style>
