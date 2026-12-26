<script setup lang="ts">
import { computed, provide, ref } from 'vue'
import { useNotificationStore } from '@/common/stores/notification'
import AveragePulseChart from '@/modules/analytics/components/charts/AveragePulseChart.vue'
import CumulativeAreaChart from '@/modules/analytics/components/charts/CumulativeAreaChart.vue'
import SharesDonutChart from '@/modules/analytics/components/charts/SharesDonutChart.vue'
import TimelineStackedChart from '@/modules/analytics/components/charts/TimelineStackedChart.vue'
import DashboardKpiCards from '@/modules/analytics/components/dashboard/DashboardKpiCards.vue'
import DashboardFilterBar from '@/modules/analytics/components/filters/DashboardFilterBar.vue'
import ReportFilterBar from '@/modules/analytics/components/filters/ReportFilterBar.vue'
import ReportEntriesTable from '@/modules/analytics/components/reports/ReportEntriesTable.vue'
import ReportExportHistory from '@/modules/analytics/components/reports/ReportExportHistory.vue'
import ReportExportMenu from '@/modules/analytics/components/reports/ReportExportMenu.vue'
import ReportExportSettingsDialog from '@/modules/analytics/components/reports/ReportExportSettingsDialog.vue'
import ReportPipelineBuilder from '@/modules/analytics/components/reports/ReportPipelineBuilder.vue'
import ReportSearchInput from '@/modules/analytics/components/reports/ReportSearchInput.vue'
import ReportTree from '@/modules/analytics/components/reports/ReportTree.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import type { ClientShareDto, ReportEntriesPage, ReportExportHistoryItem, ReportFilterState, ReportTreeNodeDto, TimelinePointDto } from '@/modules/analytics/types'
import LiveFilterBar from '@/modules/live/components/LiveFilterBar.vue'
import LiveMemberRow from '@/modules/live/components/LiveMemberRow.vue'
import LiveProjectDonut from '@/modules/live/components/LiveProjectDonut.vue'
import LivePulseChart from '@/modules/live/components/LivePulseChart.vue'
import type { LiveFilterState, LiveMemberDto } from '@/modules/live/types'
import { timeEntryOptionsKey } from '@/modules/tracker/utils/entryContext'
import { demoClients, demoMembers, demoProjects, demoTags, today, weekEnd, weekStart } from './demoData'

const notify = useNotificationStore()
const options = { clients: demoClients, projects: demoProjects, tags: demoTags, members: demoMembers }
provide(timeEntryOptionsKey, options)
const dashboardFilters = ref({ from: weekStart, to: weekEnd })
const filters = ref<ReportFilterState>({
  from: weekStart, to: weekEnd, clientIds: [], projectIds: [], userIds: [], tagIds: [],
  includeWithoutProject: true, searchQuery: '', groupBy: ['CLIENT', 'PROJECT']
})
const liveFilters = ref<LiveFilterState>({ clientId: null, projectId: null, searchQuery: '' })
const historyState = ref('content')
const entriesState = ref<'content' | 'loading' | 'empty' | 'error'>('content')
const dashboardState = ref<'content' | 'loading' | 'empty' | 'error'>('content')
const liveState = ref<'content' | 'loading' | 'empty' | 'error' | 'forbidden'>('content')
const exportOpen = ref(false)
const expandTrigger = ref(0)
const collapseTrigger = ref(0)
const entryPage = ref(1)

const summary = { totalSeconds: 30000, averageSecondsPerActiveDay: 10000 }
const reportEntries = computed<ReportEntriesPage>(() => ({
  content: demoMembers.map((member, index) => {
    const start = today.subtract(entryPage.value - 1, 'day').hour(9 + index * 2).minute(0).second(0)
    return {
      id: entryPage.value * 10 + index, description: 'Подготовка макетов', startTime: start.toISOString(),
      endTime: start.add(1, 'hour').toISOString(), duration: 3600, projectId: 4, projectName: 'Лендинг ЖК «Северный парк»',
      userId: member.userId, userName: member.userName, clientId: 2, clientName: 'Гранд-Строй', clientColor: 'COLOR_03',
      tags: demoTags.slice(0, 3), isManual: index === 0
    }
  }),
  page: { size: 2, number: entryPage.value - 1, totalElements: 4, totalPages: 2 }
}))
const displayedReportEntries = computed<ReportEntriesPage>(() => entriesState.value === 'empty'
  ? { content: [], page: { size: 2, number: 0, totalElements: 0, totalPages: 0 } }
  : reportEntries.value)
const timeline: TimelinePointDto[] = [7200, 12600, 5400].map((totalSeconds, index) => ({
  date: today.subtract(2 - index, 'day').format('YYYY-MM-DD'),
  totalSeconds,
  projectBreakdown: demoProjects.filter(project => [1, 4, 6].includes(project.id)).map((project, i) => ({
    projectId: project.id, projectName: project.name, clientId: project.clientId, clientName: project.clientName,
    clientColor: project.clientColor, seconds: i === 0 ? totalSeconds * 2 / 3 : totalSeconds / 3
  }))
}))
const shares: ClientShareDto[] = demoClients.slice(0, 2).map((client, index) => {
  const percentage = index === 0 ? 70 : 30
  const totalSeconds = 300 * percentage
  return {
    clientId: client.id, clientName: client.name, color: client.color, totalSeconds, percentage,
    projects: demoProjects.filter(project => project.clientId === client.id && !project.isArchived).slice(0, 1)
      .map(project => ({ projectId: project.id, projectName: project.name, totalSeconds, percentage }))
  }
})
const pulse = [9, 10, 11, 12, 14, 15, 16].map((hour, i) => ({
  hour, averageSeconds: [1300, 2400, 2700, 1600, 1200, 2100, 1500][i] ?? 0
}))
const liveMembers: LiveMemberDto[] = demoMembers.map((member, index) => ({
  ...member, isActive: index === 0, todayTrackedSeconds: index === 0 ? 7200 : 3600,
  currentTimer: index === 0 ? {
    timeEntryId: 1, projectId: 1, projectName: 'Администрирование', description: 'Подготовка плана',
    startTime: today.subtract(18, 'minute').toISOString()
  } : null,
  lastCompletedEntry: index === 0 ? null : {
    timeEntryId: 2, projectId: 4, projectName: 'Лендинг ЖК «Северный парк»', description: 'Правки дизайна',
    durationSeconds: 3600, endTime: today.subtract(1, 'hour').toISOString()
  }
}))
const filteredMembers = computed(() => liveMembers.filter(member => {
  const projectId = member.currentTimer?.projectId ?? member.lastCompletedEntry?.projectId
  const project = demoProjects.find(item => item.id === projectId)
  return (!liveFilters.value.clientId || project?.clientId === liveFilters.value.clientId)
    && (!liveFilters.value.projectId || projectId === liveFilters.value.projectId)
    && member.userName.toLowerCase().includes(liveFilters.value.searchQuery.trim().toLowerCase())
}))
const history: ReportExportHistoryItem[] = [{
  id: 1, fileName: 'temly-report.xlsx', createdByUserId: 1, createdByName: 'Алексей Смирнов',
  createdAt: today.toISOString(), expiresAt: today.add(7, 'day').toISOString(),
  filterSnapshot: {
    from: weekStart, to: weekEnd, timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone,
    clients: demoClients.slice(0, 2), projects: demoProjects.slice(0, 2), tags: demoTags.slice(0, 2),
    users: demoMembers.map(member => ({ id: member.userId, name: member.userName })),
    includeWithoutProject: false, searchQuery: 'Дизайн'
  }
}]
const tree = computed<ReportTreeNodeDto[]>(() => {
  if (!'Лендинг ЖК «Северный парк» Гранд-Строй'.toLowerCase().includes(filters.value.searchQuery.trim().toLowerCase())) return []
  return filters.value.groupBy.reduceRight<ReportTreeNodeDto[]>((children, dimension, index) => [{
    dimension, id: index + 1, label: { CLIENT: 'Гранд-Строй', PROJECT: 'Лендинг ЖК «Северный парк»', USER: 'Алексей Смирнов', DATE: today.format('YYYY-MM-DD'), DESCRIPTION: 'Подготовка макетов' }[dimension],
    totalDurationSeconds: 7200, percentage: 100, entriesCount: 3, children, entries: null
  }], [])
})
</script>

<template>
  <div class="ui-kit-report-examples d-flex flex-column ga-4">
    <h3 class="text-subtitle-1 font-weight-bold">Отчёты</h3>
    <div class="ui-kit-tracker-demo d-flex flex-column ga-4">
      <UiKitFormControls fill="light" typography="control" menu-typography="menu">
        <ReportFilterBar v-model:filters="filters" :options="options" ui-kit-demo />
        <ReportSearchInput v-model="filters.searchQuery" ui-kit-demo />
      </UiKitFormControls>
    </div>
    <ReportPipelineBuilder v-model="filters.groupBy" ui-kit-demo @expand-all="expandTrigger++" @collapse-all="collapseTrigger++" />
    <ReportTree :roots="tree" :is-loading="false" ui-kit-demo :expand-all-trigger="expandTrigger" :collapse-all-trigger="collapseTrigger" />
    <h3 class="text-subtitle-1 font-weight-bold">Записи отчёта</h3>
    <v-btn-toggle v-model="entriesState" mandatory divided density="compact" class="flex-wrap h-auto mb-2">
      <v-btn value="content" class="text-none">Данные</v-btn>
      <v-btn value="loading" class="text-none">Загрузка</v-btn>
      <v-btn value="empty" class="text-none">Пусто</v-btn>
      <v-btn value="error" class="text-none">Ошибка</v-btn>
    </v-btn-toggle>
    <div class="ui-kit-tracker-demo">
      <ReportEntriesTable
        v-model:page="entryPage"
        :data="displayedReportEntries"
        :is-loading="entriesState === 'loading'"
        :is-error="entriesState === 'error'"
        read-only
        ui-kit-demo
      />
    </div>
    <div class="d-flex flex-wrap align-center justify-space-between ga-3">
      <ReportExportMenu @export="exportOpen = true" @export-invoice="exportOpen = true" />
      <v-btn-toggle v-model="historyState" mandatory divided density="compact" class="flex-wrap h-auto">
        <v-btn value="content" class="text-none">Данные</v-btn>
        <v-btn value="loading" class="text-none">Загрузка</v-btn>
        <v-btn value="empty" class="text-none">Пусто</v-btn>
        <v-btn value="error" class="text-none">Ошибка</v-btn>
      </v-btn-toggle>
    </div>
    <ReportExportHistory
      :items="historyState === 'empty' ? [] : history"
      :options="options"
      ui-kit-demo
      :is-loading="historyState === 'loading'"
      :is-error="historyState === 'error'"
      :downloading-id="null"
      @retry="historyState = 'content'"
      @download="notify.success('Файл в демонстрации не скачивается')"
    />
    <ReportExportSettingsDialog
      v-model="exportOpen"
      :filters="filters"
      :options="options"
      :is-exporting="false"
      ui-kit-demo
      @export="exportOpen = false; notify.success('Образец настроек экспорта сохранён')"
    />

    <h3 class="text-subtitle-1 font-weight-bold">Обзор</h3>
    <v-btn-toggle v-model="dashboardState" mandatory divided density="compact" class="flex-wrap h-auto">
      <v-btn value="content" class="text-none" @click="dashboardState = 'content'">Данные</v-btn>
      <v-btn value="loading" class="text-none" @click="dashboardState = 'loading'">Загрузка</v-btn>
      <v-btn value="empty" class="text-none" @click="dashboardState = 'empty'">Пусто</v-btn>
      <v-btn value="error" class="text-none" @click="dashboardState = 'error'">Ошибка</v-btn>
    </v-btn-toggle>
    <template v-if="dashboardState === 'content'">
      <UiKitFormControls fill="light" typography="control" menu-typography="menu">
        <DashboardFilterBar v-model:filters="dashboardFilters" ui-kit-demo />
      </UiKitFormControls>
      <DashboardKpiCards :summary="summary" ui-kit-demo />
      <div class="chart-grid">
        <TimelineStackedChart :timeline="timeline" ui-kit-demo />
        <CumulativeAreaChart :timeline="timeline" ui-kit-demo />
        <SharesDonutChart :client-shares="shares" title="Время по клиентам" ui-kit-demo />
        <AveragePulseChart :pulse="pulse" ui-kit-demo />
      </div>
    </template>
    <div v-if="dashboardState === 'loading'" class="ui-kit-dashboard-state">
      <LoadingIndicator :size="40" />
    </div>
    <EmptyState
      v-if="dashboardState === 'empty'"
      class="ui-kit-empty-state"
      title="Нет данных за выбранный период"
      subtitle="За выбранный период нет записей времени. Измените период или фильтры."
      icon="mdi-chart-box-outline"
      min-height="280px"
    />
    <v-alert v-if="dashboardState === 'error'" type="warning" variant="tonal">Не удалось загрузить показатели обзора. Попробуйте обновить данные.</v-alert>

    <h3 class="text-subtitle-1 font-weight-bold">Сейчас</h3>
    <v-btn-toggle v-model="liveState" mandatory divided density="compact" class="flex-wrap h-auto">
      <v-btn value="content" class="text-none" @click="liveState = 'content'">Данные</v-btn>
      <v-btn value="loading" class="text-none" @click="liveState = 'loading'">Загрузка</v-btn>
      <v-btn value="empty" class="text-none" @click="liveState = 'empty'">Пусто</v-btn>
      <v-btn value="error" class="text-none" @click="liveState = 'error'">Ошибка</v-btn>
      <v-btn value="forbidden" class="text-none" @click="liveState = 'forbidden'">Нет доступа</v-btn>
    </v-btn-toggle>
    <template v-if="liveState === 'content'">
      <UiKitFormControls fill="light" typography="control" menu-typography="menu">
        <LiveFilterBar v-model:filters="liveFilters" :options="options" :summary="{ totalMembersCount: 2, activeMembersCount: 1, totalTrackedTodaySeconds: 10800 }" ui-kit-demo />
      </UiKitFormControls>
      <div class="chart-grid">
        <LivePulseChart :pulse="pulse.map(point => ({ hour: point.hour, totalSeconds: point.averageSeconds, activeUsersCount: 2 }))" :members="liveMembers" ui-kit-demo />
        <LiveProjectDonut
          :shares="[{ projectId: 1, projectName: 'Администрирование', totalSeconds: 7200, percentage: 66.7 }, { projectId: 4, projectName: 'Лендинг ЖК «Северный парк»', totalSeconds: 3600, percentage: 33.3 }]"
          :summary-total="10800"
          :members="liveMembers"
          :projects="demoProjects"
          ui-kit-demo
        />
      </div>
      <LiveMemberRow v-for="member in filteredMembers" :key="member.userId" :member="member" :display-name="member.userName" :projects="demoProjects" ui-kit-demo />
      <EmptyState v-if="filteredMembers.length === 0" title="Участники не найдены" subtitle="Измените фильтры или поисковый запрос." icon="mdi-account-search-outline" />
    </template>
    <div v-if="liveState === 'loading'" class="ui-kit-dashboard-state">
      <LoadingIndicator :size="40" />
    </div>
    <EmptyState
      v-if="liveState === 'empty'"
      class="ui-kit-empty-state"
      title="Пока нет активности"
      subtitle="Активные таймеры команды появятся здесь."
      icon="mdi-account-clock-outline"
      min-height="280px"
    />
    <v-alert v-if="liveState === 'error'" type="warning" variant="tonal">Не удалось загрузить данные активности команды.</v-alert>
    <EmptyState
      v-if="liveState === 'forbidden'"
      class="ui-kit-empty-state"
      title="Нет доступа"
      subtitle="Для просмотра текущей активности необходимы соответствующие права в пространстве"
      icon="mdi-lock-outline"
      min-height="280px"
    />
  </div>
</template>

<style scoped>
.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.chart-grid > * {
  min-width: 0;
}

.ui-kit-dashboard-state {
  display: flex;
  min-height: 280px;
  align-items: center;
  justify-content: center;
  color: var(--ui-kit-primary);
}

@media (max-width: 900px) {
  .chart-grid { grid-template-columns: 1fr; }
}
</style>
