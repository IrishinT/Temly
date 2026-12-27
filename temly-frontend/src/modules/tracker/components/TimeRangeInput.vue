<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { buildIsoFromParts, clampDigits, isoToTimeParts, resolveEndIso } from '../utils/timeInput'

const { t } = useI18n()

const props = withDefaults(
  defineProps<{
    startTime: string
    endTime: string | null
    daysOffset?: number
    disabled?: boolean
  }>(),
  { disabled: false }
)

const emit = defineEmits<{
  (e: 'save', payload: { startTime: string; endTime: string }): void
}>()

const startH = ref('00')
const startM = ref('00')
const endH = ref('00')
const endM = ref('00')

const inputStartH = ref<HTMLInputElement | null>(null)
const inputStartM = ref<HTMLInputElement | null>(null)
const inputEndH = ref<HTMLInputElement | null>(null)
const inputEndM = ref<HTMLInputElement | null>(null)

let lastSavedRange = ''

function syncFromProps() {
  const start = isoToTimeParts(props.startTime)
  const end = props.endTime ? isoToTimeParts(props.endTime) : start
  startH.value = start.h
  startM.value = start.m
  endH.value = end.h
  endM.value = end.m
  lastSavedRange = `${startH.value}:${startM.value}-${endH.value}:${endM.value}`
}

watch(() => [props.startTime, props.endTime], syncFromProps, { immediate: true })

function getIsoDates() {
  const startTime = buildIsoFromParts(props.startTime, startH.value, startM.value)
  return { startTime, endTime: resolveEndIso(startTime, endH.value, endM.value) }
}

function triggerSave() {
  if (props.disabled) return
  startH.value = (startH.value || '0').padStart(2, '0')
  startM.value = (startM.value || '0').padStart(2, '0')
  endH.value = (endH.value || '0').padStart(2, '0')
  endM.value = (endM.value || '0').padStart(2, '0')

  const currentRange = `${startH.value}:${startM.value}-${endH.value}:${endM.value}`
  if (currentRange !== lastSavedRange) {
    lastSavedRange = currentRange
    emit('save', getIsoDates())
  }
}

function handleContainerBlur(e: FocusEvent) {
  const container = e.currentTarget as HTMLElement
  const related = e.relatedTarget as Node | null
  if (!container.contains(related)) triggerSave()
}

function handleInput(field: 'startH' | 'startM' | 'endH' | 'endM') {
  const isHour = field.endsWith('H')
  let val = ''
  if (field === 'startH') val = startH.value
  if (field === 'startM') val = startM.value
  if (field === 'endH') val = endH.value
  if (field === 'endM') val = endM.value

  val = clampDigits(val, 2)

  if (isHour) {
    if (Number(val) > 23) val = '23'
    if (val.length === 1 && Number(val) > 2) val = '0' + val
  } else {
    if (Number(val) > 59) val = '59'
    if (val.length === 1 && Number(val) > 5) val = '0' + val
  }

  if (field === 'startH') startH.value = val
  if (field === 'startM') startM.value = val
  if (field === 'endH') endH.value = val
  if (field === 'endM') endM.value = val

  if (val.length === 2) {
    if (field === 'startH') { inputStartM.value?.focus(); inputStartM.value?.select() }
    else if (field === 'startM') { inputEndH.value?.focus(); inputEndH.value?.select() }
    else if (field === 'endH') { inputEndM.value?.focus(); inputEndM.value?.select() }
  }
}

function handleKeydown(field: 'startH' | 'startM' | 'endH' | 'endM', e: KeyboardEvent) {
  if (e.key === 'Enter') {
    e.preventDefault(); (e.target as HTMLInputElement).blur(); triggerSave()
    return
  }
  const isHour = field.endsWith('H')
  const max = isHour ? 23 : 59

  if (e.key === 'ArrowUp' || e.key === 'ArrowDown') {
    e.preventDefault()
    let num = 0
    if (field === 'startH') num = Number(startH.value)
    if (field === 'startM') num = Number(startM.value)
    if (field === 'endH') num = Number(endH.value)
    if (field === 'endM') num = Number(endM.value)

    num = e.key === 'ArrowUp' ? (num + 1) % (max + 1) : (num - 1 + (max + 1)) % (max + 1)

    const formatted = String(num).padStart(2, '0')
    if (field === 'startH') startH.value = formatted
    if (field === 'startM') startM.value = formatted
    if (field === 'endH') endH.value = formatted
    if (field === 'endM') endM.value = formatted
    return
  }

  if (e.key === 'Backspace') {
    const input = e.target as HTMLInputElement
    if (input.selectionStart === 0 && input.selectionEnd === 0) {
      if (field === 'startM') { inputStartH.value?.focus(); inputStartH.value?.select() }
      else if (field === 'endH') { inputStartM.value?.focus(); inputStartM.value?.select() }
      else if (field === 'endM') { inputEndH.value?.focus(); inputEndH.value?.select() }
    }
  }

  if (e.key === 'ArrowLeft' && (e.target as HTMLInputElement).selectionStart === 0) {
    if (field === 'startM') { inputStartH.value?.focus(); inputStartH.value?.select() }
    else if (field === 'endH') { inputStartM.value?.focus(); inputStartM.value?.select() }
    else if (field === 'endM') { inputEndH.value?.focus(); inputEndH.value?.select() }
  }
  if (e.key === 'ArrowRight' && (e.target as HTMLInputElement).selectionEnd === (e.target as HTMLInputElement).value.length) {
    if (field === 'startH') { inputStartM.value?.focus(); inputStartM.value?.select() }
    else if (field === 'startM') { inputEndH.value?.focus(); inputEndH.value?.select() }
    else if (field === 'endH') { inputEndM.value?.focus(); inputEndM.value?.select() }
  }
}

function handleFocus(e: FocusEvent) {
  (e.target as HTMLInputElement).select()
}

const displayDaysOffset = computed(() => {
  if (props.daysOffset !== undefined) return props.daysOffset

  // Локальный фоллбэк, если сервер не прислал (для ручного ввода)
  const sH = Number(startH.value); const sM = Number(startM.value)
  const eH = Number(endH.value); const eM = Number(endM.value)
  return (eH < sH || (eH === sH && eM < sM)) ? 1 : 0
})
</script>

<template>
  <div class="time-range-cells d-flex align-center" @focusout="handleContainerBlur">
    <input ref="inputStartH" v-model="startH" type="text" inputmode="numeric" maxlength="2" class="time-cell" :aria-label="t('tracker.audit.fields.startTime') + ' · ' + t('tracker.hourShort')" :disabled="disabled" @input="handleInput('startH')" @keydown="handleKeydown('startH', $event)" @focus="handleFocus" />
    <span class="colon">:</span>
    <input ref="inputStartM" v-model="startM" type="text" inputmode="numeric" maxlength="2" class="time-cell" :aria-label="t('tracker.audit.fields.startTime') + ' · ' + t('tracker.minuteShort')" :disabled="disabled" @input="handleInput('startM')" @keydown="handleKeydown('startM', $event)" @focus="handleFocus" />
    <span class="dash">–</span>
    <input ref="inputEndH" v-model="endH" type="text" inputmode="numeric" maxlength="2" class="time-cell" :aria-label="t('tracker.audit.fields.endTime') + ' · ' + t('tracker.hourShort')" :disabled="disabled" @input="handleInput('endH')" @keydown="handleKeydown('endH', $event)" @focus="handleFocus" />
    <span class="colon">:</span>
    <input ref="inputEndM" v-model="endM" type="text" inputmode="numeric" maxlength="2" class="time-cell" :aria-label="t('tracker.audit.fields.endTime') + ' · ' + t('tracker.minuteShort')" :disabled="disabled" @input="handleInput('endM')" @keydown="handleKeydown('endM', $event)" @focus="handleFocus" />

    <span
      class="next-day-badge"
      :class="{ 'next-day-badge--hidden': displayDaysOffset <= 0 }"
      :title="displayDaysOffset > 0 ? t('tracker.nextDayBadge') : undefined"
      :aria-hidden="displayDaysOffset <= 0"
    >
      +{{ displayDaysOffset || 1 }}
    </span>
  </div>
</template>

<style scoped>
.next-day-badge {
  flex: none;
  align-self: flex-start;
  font-size: 0.75rem;
  line-height: 1;
  font-family: var(--v-font-body);
  font-weight: bold;
  color: var(--primary);
  user-select: none;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.next-day-badge--hidden { visibility: hidden; }
.time-range-cells {
  display: inline-flex;
  align-items: center;
  gap: var(--space-tight);
}
.time-cell {
  width: 42px; height: 38px;
  background: var(--field-fill, var(--field-fill-light));
  border: 1px solid var(--control-border);
  border-radius: var(--radius-control);
  font-variant-numeric: tabular-nums;
  color: var(--text-primary); font-family: var(--v-font-body); font-size: 1.15rem; font-weight: 600;
  text-align: center; outline: none; padding: 0; margin: 0; transition: all 0.15s ease;
}
.time-cell:hover:not(:disabled) { border-color: var(--field-border); background: var(--surface-elevated); }
.time-cell:disabled { opacity: 0.5; cursor: not-allowed; }
.time-cell:focus { border-color: var(--primary); background: var(--selection-bg); box-shadow: inset 0 0 0 1px var(--primary); }
.colon, .dash { color: var(--text-secondary); font-family: var(--v-font-body); font-size: var(--type-control-size); font-weight: 500; user-select: none; }
.dash { margin-inline: var(--space-1); }

</style>
