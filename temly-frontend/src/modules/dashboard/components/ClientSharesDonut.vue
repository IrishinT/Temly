<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getPaletteColorHex, hexToRgba } from '@/common/utils/colors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { ClientShareDto } from '../types'

const props = defineProps<{
  shares: ClientShareDto[]
}>()

const { t } = useI18n()

const chartOption = computed(() => {
  const innerClientData: any[] = []
  const outerProjectData: any[] = []

  props.shares.forEach(client => {
    const baseColor = getPaletteColorHex(client.color)
    
    // Внутреннее кольцо (Клиенты)
    innerClientData.push({
      value: client.totalSeconds,
      name: client.clientName || 'Без клиента',
      percentage: client.percentage,
      itemStyle: { color: baseColor }
    })

    // Внешнее кольцо (Проекты)
    client.projects.forEach((project, index) => {
      // Слегка меняем прозрачность проектов одного клиента, чтобы они визуально разделялись
      const opacity = 1 - (index * 0.15)
      outerProjectData.push({
        value: project.totalSeconds,
        name: project.projectName || t('reports.summary.noProject'),
        clientName: client.clientName || 'Без клиента',
        percentage: project.percentage, // Доля проекта от общего времени
        itemStyle: { color: hexToRgba(baseColor, Math.max(0.4, opacity)) }
      })
    })
  })

  return {
    tooltip: {
      trigger: 'item',
      confine: true,
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: any) => {
        const title = p.seriesIndex === 0 ? p.data.name : `${p.data.clientName} / ${p.data.name}`
        
        return `<div style="display:flex;align-items:flex-start;gap:8px;margin-bottom:8px;max-width:280px;white-space:normal;line-height:1.4;">
                  <span style="margin-top:4px;">${p.marker}</span>
                  <span style="font-weight:bold;word-break:break-word;">${title}</span>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;">
                  <span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(p.data.value)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span>${t('dashboard.charts.share')}</span> <b>${p.data.percentage}%</b>
                </div>`
      }
    },
    series: [
      {
        name: 'Клиенты',
        type: 'pie',
        radius: ['0%', '45%'], // Внутренний круг
        itemStyle: { borderColor: '#20222c', borderWidth: 2 },
        label: { show: false },
        data: innerClientData
      },
      {
        name: 'Проекты',
        type: 'pie',
        radius: ['55%', '80%'], // Внешнее кольцо
        itemStyle: { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 },
        label: { show: false },
        data: outerProjectData
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-chart-donut" color="#06b6d4" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">Распределение времени</h3>
    </div>
    <div class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.chart-container { height: 320px; width: 100%; }
</style>