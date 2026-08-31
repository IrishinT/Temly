<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { useReportFilters } from './composables/useReportFilters'
import ReportFilterBar from './components/ReportFilterBar.vue'
import ReportPipelineBuilder from './components/ReportPipelineBuilder.vue'

const { t } = useI18n()
const { filters } = useReportFilters()

</script>

<template>
  <div class="reports-view">
    <header class="mb-6">
      <h2 class="mb-4">{{ t('reports.title') }}</h2>
      
      <!-- Панель фильтров -->
      <ReportFilterBar :filters="filters" class="mb-3" />

      <!-- Конструктор цепочки группировки -->
      <ReportPipelineBuilder v-model="filters.groupBy" class="mb-6" />
    </header>

    <v-card class="pa-6 border rounded-xl bg-surface" elevation="0">
      <p class="text-medium-emphasis">Тест</p>
    </v-card>
  </div>
</template>

<style scoped>
.reports-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface {
  background: var(--code-bg) !important;
}
</style>