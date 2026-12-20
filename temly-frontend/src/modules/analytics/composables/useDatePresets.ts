import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import isoWeek from 'dayjs/plugin/isoWeek'

dayjs.extend(isoWeek)

export interface DatePresetsProps {
  from: string
  to: string
}

export type DatePresetsEmit = {
  (e: 'update:from', val: string): void
  (e: 'update:to', val: string): void
}

export function useDatePresets(
  props: DatePresetsProps,
  emit: DatePresetsEmit
) {
  const { t } = useI18n()

  const presetGenerators = {
    today: () => [dayjs().startOf('day'), dayjs().endOf('day')],
    yesterday: () => [dayjs().subtract(1, 'day').startOf('day'), dayjs().subtract(1, 'day').endOf('day')],
    thisWeek: () => [dayjs().startOf('isoWeek'), dayjs().endOf('isoWeek')],
    lastWeek: () => [dayjs().subtract(1, 'week').startOf('isoWeek'), dayjs().subtract(1, 'week').endOf('isoWeek')],
    thisMonth: () => [dayjs().startOf('month'), dayjs().endOf('month')],
    lastMonth: () => [dayjs().subtract(1, 'month').startOf('month'), dayjs().subtract(1, 'month').endOf('month')],
    thisYear: () => [dayjs().startOf('year'), dayjs().endOf('year')],
    lastYear: () => [dayjs().subtract(1, 'year').startOf('year'), dayjs().subtract(1, 'year').endOf('year')],
  }

  const presetsList = computed(() => [
    { title: t('reports.presets.today'), value: 'today' },
    { title: t('reports.presets.yesterday'), value: 'yesterday' },
    { title: t('reports.presets.thisWeek'), value: 'thisWeek' },
    { title: t('reports.presets.lastWeek'), value: 'lastWeek' },
    { title: t('reports.presets.thisMonth'), value: 'thisMonth' },
    { title: t('reports.presets.lastMonth'), value: 'lastMonth' },
    { title: t('reports.presets.thisYear'), value: 'thisYear' },
    { title: t('reports.presets.lastYear'), value: 'lastYear' },
    { title: t('reports.presets.custom'), value: 'custom' },
  ])

  const selectedPreset = computed({
    get() {
      const fromStr = dayjs(props.from).format('YYYY-MM-DD')
      const toStr = dayjs(props.to).format('YYYY-MM-DD')
      for (const [key, getRange] of Object.entries(presetGenerators)) {
        const [start, end] = getRange()
        if (start.format('YYYY-MM-DD') === fromStr && end.format('YYYY-MM-DD') === toStr) return key
      }
      return 'custom'
    },
    set(val) {
      if (val !== 'custom' && presetGenerators[val as keyof typeof presetGenerators]) {
        const [start, end] = presetGenerators[val as keyof typeof presetGenerators]()
        emit('update:from', start.toISOString())
        emit('update:to', end.toISOString())
      }
    }
  })

  const dateRange = computed({
    get: (): [Date, Date] => [new Date(props.from), new Date(props.to)],
    set(val: [Date, Date] | null) {
      if (val && val.length === 2) {
        emit('update:from', dayjs(val[0]).startOf('day').toISOString())
        emit('update:to', dayjs(val[1]).endOf('day').toISOString())
      }
    }
  })

  const formattedDateRange = computed(() => {
    const start = dayjs(props.from).format('DD.MM.YYYY')
    const end = props.to ? dayjs(props.to).format('DD.MM.YYYY') : start
    return `${start} — ${end}`
  })

  return { presetsList, selectedPreset, dateRange, formattedDateRange }
}
