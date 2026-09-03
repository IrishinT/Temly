<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { DashboardSummaryDto } from '../types'

defineProps<{
  summary: DashboardSummaryDto
  isPersonal: boolean
}>()

const { t } = useI18n()
</script>

<template>
  <v-row class="mb-4">
    <!-- 1. Всего времени -->
    <v-col cols="12" sm="6" lg="3">
      <v-card class="kpi-card pa-4 rounded-xl border d-flex align-center ga-4" elevation="0">
        <v-avatar color="var(--accent-bg)" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-timer-outline" color="primary" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.totalTime') }}
          </div>
          <div class="text-h5 font-weight-bold text-truncate kpi-value">
            {{ formatSummaryDuration(summary.totalSeconds) }}
          </div>
        </div>
      </v-card>
    </v-col>

    <!-- 2. Количество записей -->
    <v-col cols="12" sm="6" lg="3">
      <v-card class="kpi-card pa-4 rounded-xl border d-flex align-center ga-4" elevation="0">
        <v-avatar color="rgba(16, 185, 129, 0.15)" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-format-list-checks" color="#10b981" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
           {{ t('dashboard.kpi.totalEntries') }}
          </div>
          <div class="text-h5 font-weight-bold text-truncate kpi-value">
            {{ summary.totalEntriesCount }}
          </div>
        </div>
      </v-card>
    </v-col>

    <!-- 3. В среднем за день -->
    <v-col cols="12" sm="6" lg="3">
      <v-card class="kpi-card pa-4 rounded-xl border d-flex align-center ga-4" elevation="0">
        <v-avatar color="rgba(245, 158, 11, 0.15)" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-chart-bell-curve-cumulative" color="#f59e0b" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.avgDaily') }}
          </div>
          <div class="text-h5 font-weight-bold text-truncate kpi-value">
            {{ formatSummaryDuration(summary.averageSecondsPerActiveDay) }}
          </div>
        </div>
      </v-card>
    </v-col>

    <!-- 4. Активность команды (только для командных пространств) -->
    <v-col v-if="!isPersonal" cols="12" sm="6" lg="3">
      <v-card class="kpi-card pa-4 rounded-xl border d-flex align-center ga-4" elevation="0">
        <v-avatar color="rgba(6, 182, 212, 0.15)" size="48" class="rounded-lg flex-shrink-0">
          <v-icon icon="mdi-account-group-outline" color="#06b6d4" size="28" />
        </v-avatar>
        <div class="min-w-0">
          <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold text-truncate">
            {{ t('dashboard.kpi.teamMembers') }}
          </div>
          <!-- Выравниваем цифры в одну строку с одинаковым шрифтом -->
          <div class="text-h5 font-weight-bold text-truncate kpi-value">
            {{ summary.activeMembersCount }} 
            <span class="text-body-1 text-medium-emphasis ml-1">/ {{ summary.totalMembersCount }}</span>
          </div>
        </div>
      </v-card>
    </v-col>
  </v-row>
</template>

<style scoped>
.kpi-card {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
  transition: border-color 0.2s ease;
}

.kpi-card:hover {
  border-color: rgba(255, 255, 255, 0.3) !important;
}

.kpi-value {
  color: var(--text-h);
  font-family: var(--sans);
  letter-spacing: 0.02em;
}

.line-height-1 {
  line-height: 1;
}
</style>