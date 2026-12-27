<script setup lang="ts">
import '@/modules/analytics/components/charts/Chart.css'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useLiveActivity } from './composables/useLiveActivity'

import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import LivePulseChart from './components/LivePulseChart.vue'
import LiveProjectDonut from './components/LiveProjectDonut.vue'
import LiveFilterBar from './components/LiveFilterBar.vue'
import LiveMemberRow from './components/LiveMemberRow.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

// Блокируем доступ, если юзер не админ или это личное пространство
const canAccess = computed(() => workspaceStore.canViewLive)

// Если есть доступ, запускаем композибл (внутри него стоит enabled: canAccess)
const { activityData, filteredMembers, filters, isLoading, isError, refetch, displayNames } = useLiveActivity()
</script>

<template>
  <div class="live-view">
    <EmptyState v-if="!canAccess" size="section" icon="mdi-lock-outline" :title="t('live.accessDeniedTitle')" :subtitle="t('live.accessDeniedDesc')" />
    <LoadingIndicator v-else-if="isLoading && !activityData" />
    <EmptyState v-else-if="isError && !activityData" icon="mdi-alert-circle-outline" :title="t('live.loadError')">
      <template #actions>
        <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="refetch()">{{ t('common.retry') }}</BaseButton>
      </template>
    </EmptyState>
    <template v-else-if="activityData">
      <LiveFilterBar :filters="filters" :summary="activityData.summary" @update:filters="Object.assign(filters, $event)" />
      <div class="chart-grid mb-4">
        <LivePulseChart :pulse="activityData.hourlyPulse" :members="activityData.members" />
        <LiveProjectDonut
          :shares="activityData.projectShare"
          :summary-total="activityData.summary.totalTrackedTodaySeconds"
          :members="activityData.members"
        />
      </div>
      <EmptyState v-if="filteredMembers.length === 0" size="section" icon="mdi-account-search-outline" :title="t('live.noMembersFound')" />
      <!-- Автоматическая анимация строк при фильтрации -->
      <div v-else v-auto-animate class="d-flex flex-column">
        <LiveMemberRow
          v-for="member in filteredMembers"
          :key="member.userId"
          :member="member"
          :display-name="displayNames.get(member.userId) ?? member.userName"
        />
      </div>
    </template>
  </div>
</template>
<style>
@keyframes live-pulse {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 color-mix(in srgb, var(--semantic-success) 58%, transparent); }
  70% { transform: scale(1); box-shadow: 0 0 0 5px transparent; }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 transparent; }
}
</style>
