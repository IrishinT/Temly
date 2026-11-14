<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useLiveActivity } from './composables/useLiveActivity'

import LivePulseChart from './components/LivePulseChart.vue'
import LiveProjectDonut from './components/LiveProjectDonut.vue'
import LiveFilterBar from './components/LiveFilterBar.vue'
import LiveMemberRow from './components/LiveMemberRow.vue'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

// Блокируем доступ, если юзер не админ или это личное пространство
const canAccess = computed(() => workspaceStore.canViewLive)

// Если есть доступ, запускаем композибл (внутри него стоит enabled: canAccess)
const { activityData, filteredMembers, filters, isLoading, displayNames } = useLiveActivity()

</script>

<template>
  <div class="live-view">
    <!-- Защитная заглушка при отсутствии прав -->
    <v-card v-if="!canAccess" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
      <v-icon icon="mdi-shield-lock-outline" size="56" color="error" class="mb-3 opacity-60" />
      <h3 class="text-h6 font-weight-bold mb-2">{{ t('live.accessDeniedTitle') }}</h3>
      <p class="text-body-2 text-medium-emphasis mb-0" style="max-width: 480px; margin: 0 auto;">
        {{ t('live.accessDeniedDesc') }}
      </p>
    </v-card>

    <div v-else>
      <header class="mb-5">
        <h2 class="d-flex align-center ga-2 mb-1">
          <v-icon icon="mdi-broadcast" color="#22c55e" size="28" style="animation: pulse-icon 1.5s infinite alternate;" />
          <span>{{ t('live.title') }}</span>
        </h2>
        <p class="text-caption text-medium-emphasis mb-0">{{ t('live.subtitle') }}</p>
      </header>

      <!-- Состояние первой загрузки -->
      <v-card v-if="isLoading && !activityData" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
        <v-progress-circular indeterminate color="#22c55e" size="48" class="mb-4" />
        <p class="text-medium-emphasis mb-0">{{ t('live.connecting') }}</p>
      </v-card>

      <template v-else-if="activityData">
        <!-- ВЕРХНИЙ БЛОК АНАЛИТИКИ (Пульс суток, а под ним распределение по проектам) -->
        <v-row class="mb-4">
          <v-col cols="12">
            <LivePulseChart
              :pulse="activityData.hourlyPulse"
              :members="activityData.members"
            />
          </v-col>
          <v-col cols="12">
            <LiveProjectDonut
              :shares="activityData.projectShare"
              :summary-total="activityData.summary.totalTrackedTodaySeconds"
              :members="activityData.members"
            />
          </v-col>
        </v-row>

        <!-- ПАНЕЛЬ ФИЛЬТРОВ И СПИСОК КОМАНДЫ -->
        <div class="mt-6">
          <LiveFilterBar :filters="filters" :summary="activityData.summary" @update:filters="Object.assign(filters, $event)" />

          <div v-if="filteredMembers.length === 0" class="py-8 text-center text-medium-emphasis border rounded-xl bg-surface">
            <v-icon icon="mdi-account-search" size="32" class="mb-2 opacity-50" />
            <div>{{ t('live.noMembersFound') }}</div>
          </div>

          <!-- Автоматическая анимация строк при фильтрации -->
          <div v-else v-auto-animate class="d-flex flex-column">
            <LiveMemberRow
              v-for="member in filteredMembers"
              :key="member.userId"
              :member="member"
              :display-name="displayNames.get(member.userId) ?? member.userName"
            />
          </div>
        </div>
      </template>

    </div>
  </div>
</template>

<style scoped>
.live-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
}

@keyframes pulse-icon {
  0% { filter: drop-shadow(0 0 2px rgba(34, 197, 94, 0.2)); transform: scale(0.95); }
  100% { filter: drop-shadow(0 0 8px rgba(34, 197, 94, 0.8)); transform: scale(1.05); }
}
</style>
