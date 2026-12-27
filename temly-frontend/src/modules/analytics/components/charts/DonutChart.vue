<script setup lang="ts">
import { computed, ref } from 'vue'
import type VChart from 'vue-echarts'
import type { EChartsOption } from 'echarts'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { chartTooltipPosition } from '@/common/ui/chartTokens'
import './Donut.css'

const props = defineProps<{
  option: EChartsOption
  seriesName: string
  items: {
    key: string
    title: string
    subtitle: string
    color: string
    totalSeconds: number
    percentage: number
    chartName: string
  }[]
  emptyText?: string
}>()

const chart = ref<InstanceType<typeof VChart> | null>(null)
const chartHost = ref<HTMLElement | null>(null)
const chartOption = computed<EChartsOption>(() => {
  const tooltip = Array.isArray(props.option.tooltip) ? props.option.tooltip[0] : props.option.tooltip
  return {
    ...props.option,
    tooltip: {
      ...tooltip,
      appendToBody: true,
      confine: false,
      position: chartTooltipPosition(() => chartHost.value, 'beside')
    }
  }
})
</script>

<template>
  <div class="donut-with-legend d-flex align-center flex-grow-1 min-w-0">
    <div ref="chartHost" class="chart-wrapper flex-shrink-0">
      <v-chart ref="chart" :option="chartOption" autoresize />
    </div>
    <div class="legend-list-container flex-grow-1 min-w-0 ml-4">
      <p v-if="!items.length && emptyText" class="ui-type-secondary text-medium-emphasis text-center">
        {{ emptyText }}
      </p>
      <div v-else class="legend-scroll-area">
        <div
          v-for="item in items"
          :key="item.key"
          class="legend-item d-flex align-start px-3 py-2 rounded-lg min-w-0"
          :title="item.subtitle ? `${item.subtitle} / ${item.title}` : item.title"
          @mouseenter="chart?.dispatchAction({ type: 'highlight', seriesName, name: item.chartName })"
          @mouseleave="chart?.dispatchAction({ type: 'downplay', seriesName, name: item.chartName })"
        >
          <div class="min-w-0 item-text-container flex-grow-1">
            <div class="legend-title-line">
              <span class="legend-color-dot flex-shrink-0" :style="{ backgroundColor: item.color }" />
              <span class="legend-title">{{ item.title }}</span>
            </div>
            <span v-if="item.subtitle" class="client-subtext ui-type-secondary d-block">{{ item.subtitle }}</span>
          </div>
          <div class="d-flex align-center ga-2 flex-shrink-0">
            <span class="ui-type-control duration-col">{{ formatSummaryDuration(item.totalSeconds) }}</span>
            <span class="percentage-badge ui-type-control">{{ Math.round(item.percentage) }}%</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
