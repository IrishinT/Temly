<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getPaletteColorHex, hexToRgba } from '@/common/utils/colors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { ClientShareDto, UserShareDto } from '@/modules/dashboard/types'

const props = withDefaults(
  defineProps<{
    clientShares: ClientShareDto[]
    userShares: UserShareDto[]
    canViewTeam?: boolean
  }>(),
  {
    clientShares: () => [],
    userShares: () => [],
    canViewTeam: false
  }
)

const { t } = useI18n()
const viewMode = ref<'clients' | 'team'>('clients')
const hasTeamData = computed(() => props.canViewTeam && props.userShares.length > 0)

const USER_COLORS = ['#06b6d4', '#aa3bff', '#3b82f6', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#f97316']

const chartOption = computed(() => {
  if (viewMode.value === 'clients') {
    const innerClientData: any[] = []
    const outerProjectData: any[] = []

    props.clientShares.forEach(client => {
      const baseColor = getPaletteColorHex(client.color)
      innerClientData.push({
        value: client.totalSeconds,
        name: client.clientName || 'Без клиента',
        percentage: client.percentage,
        itemStyle: { color: baseColor }
      })

      client.projects.forEach((project, index) => {
        const opacity = 1 - (index * 0.15)
        outerProjectData.push({
          value: project.totalSeconds,
          name: project.projectName || t('reports.summary.noProject'),
          clientName: client.clientName || 'Без клиента',
          percentage: project.percentage,
          itemStyle: { color: hexToRgba(baseColor, Math.max(0.4, opacity)) }
        })
      })
    })

    return {
      tooltip: {
        trigger: 'item', confine: true, backgroundColor: 'rgba(32, 34, 44, 0.95)', borderColor: 'rgba(255,255,255,0.1)', textStyle: { color: '#fff' },
        formatter: (p: any) => {
          const title = p.seriesIndex === 0 ? p.data.name : `${p.data.clientName} / ${p.data.name}`
          return `<div style="display:flex;align-items:flex-start;gap:8px;margin-bottom:8px;max-width:280px;white-space:normal;line-height:1.4;">
                    <span style="margin-top:4px;">${p.marker}</span><span style="font-weight:bold;word-break:break-word;">${title}</span>
                  </div>
                  <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;"><span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(p.data.value)}</b></div>
                  <div style="display:flex;justify-content:space-between;gap:16px;"><span>${t('dashboard.charts.share')}</span> <b>${p.data.percentage}%</b></div>`
        }
      },
      series: [
        { name: 'Клиенты', type: 'pie', radius: ['0%', '42%'], center: ['50%', '45%'], itemStyle: { borderColor: '#20222c', borderWidth: 2 }, label: { show: false }, data: innerClientData },
        { name: 'Проекты', type: 'pie', radius: ['50%', '76%'], center: ['50%', '45%'], itemStyle: { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 }, label: { show: false }, data: outerProjectData }
      ]
    }
  }

  const data = props.userShares.map((u, index) => ({
    value: u.totalSeconds,
    name: u.userEmail.split('@')[0],
    fullName: u.userEmail,
    itemStyle: { color: USER_COLORS[index % USER_COLORS.length] },
    percentage: u.percentage
  }))

  return {
    tooltip: {
      trigger: 'item', confine: true, backgroundColor: 'rgba(32, 34, 44, 0.95)', borderColor: 'rgba(255,255,255,0.1)', textStyle: { color: '#fff' },
      formatter: (p: any) => {
        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">${p.marker} <span style="font-weight:bold;">${p.data.fullName}</span></div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;"><span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(p.data.value)}</b></div>
                <div style="display:flex;justify-content:space-between;gap:16px;"><span>${t('dashboard.charts.share')}</span> <b>${p.data.percentage}%</b></div>`
      }
    },
    legend: { type: 'scroll', orient: 'horizontal', bottom: '0%', left: 'center', textStyle: { color: 'rgba(255,255,255,0.7)' }, pageTextStyle: { color: '#fff' }, pageIconColor: '#aa3bff' },
    series: [
      { name: 'Team', type: 'pie', radius: ['48%', '74%'], center: ['50%', '42%'], itemStyle: { borderRadius: 6, borderColor: '#20222c', borderWidth: 3 }, label: { show: false }, data }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4 d-flex flex-column h-100" elevation="0">
    <div class="d-flex align-center justify-space-between flex-wrap ga-2 mb-2">
      <div class="d-flex align-center ga-2">
        <v-icon :icon="viewMode === 'clients' ? 'mdi-domain' : 'mdi-account-group'" :color="viewMode === 'clients' ? '#06b6d4' : '#aa3bff'" size="22" />
        <span class="text-subtitle-1 font-weight-bold text-h">
          {{ viewMode === 'clients' ? t('reports.charts.projectsShare') : t('reports.charts.teamWorkload') }}
        </span>
      </div>

      <div v-if="hasTeamData" class="segmented-control">
        <button type="button" class="segmented-btn" :class="{ 'is-active': viewMode === 'clients' }" @click="viewMode = 'clients'">
          <v-icon icon="mdi-domain" size="14" /><span>Проекты</span>
        </button>
        <button type="button" class="segmented-btn" :class="{ 'is-active': viewMode === 'team' }" @click="viewMode = 'team'">
          <v-icon icon="mdi-account-outline" size="14" /><span>{{ t('reports.dimensions.user') }}</span>
        </button>
      </div>
    </div>
    <div class="chart-container flex-grow-1"><v-chart :option="chartOption" autoresize /></div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.chart-container { min-height: 280px; width: 100%; }

.segmented-control { display: inline-flex; align-items: center; background: rgba(255, 255, 255, 0.04); border: 1px solid var(--border); border-radius: 8px; padding: 3px; gap: 2px; }
.segmented-btn { display: inline-flex; align-items: center; gap: 6px; padding: 4px 10px; border-radius: 6px; border: none; background: transparent; color: var(--text); font-size: 0.8rem; font-weight: 500; cursor: pointer; transition: all 0.15s ease; user-select: none; }
.segmented-btn:hover { color: var(--text-h); background: rgba(255, 255, 255, 0.03); }
.segmented-btn.is-active { background: var(--accent); color: #ffffff !important; font-weight: 600; box-shadow: 0 1px 3px rgba(0, 0, 0, 0.25); }
</style>