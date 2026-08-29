<script setup lang="ts">
import { ref, watch, computed  } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'

const { t } = useI18n()

const props = defineProps<{
  startTime: string
  endTime: string | null
}>()

const emit = defineEmits<{
  (e: 'save', payload: { startTime: string; endTime: string }): void
}>()

// 4 клетки
const startH = ref('00')
const startM = ref('00')
const endH = ref('00')
const endM = ref('00')

// Ссылки для переключения фокуса
const inputStartH = ref<HTMLInputElement | null>(null)
const inputStartM = ref<HTMLInputElement | null>(null)
const inputEndH = ref<HTMLInputElement | null>(null)
const inputEndM = ref<HTMLInputElement | null>(null)

// Запоминаем исходные значения, чтобы не спамить сохранениями, если ничего не менялось
let lastSavedRange = ''

function syncFromProps() {
  if (props.startTime) {
    const d = dayjs(props.startTime)
    startH.value = d.format('HH')
    startM.value = d.format('mm')
  }
  if (props.endTime) {
    const d = dayjs(props.endTime)
    endH.value = d.format('HH')
    endM.value = d.format('mm')
  } else {
    endH.value = startH.value
    endM.value = startM.value
  }
  lastSavedRange = `${startH.value}:${startM.value}-${endH.value}:${endM.value}`
}

watch(() => [props.startTime, props.endTime], syncFromProps, { immediate: true })

function getIsoDates() {
  const baseDate = dayjs(props.startTime).format('YYYY-MM-DD')
  
  let start = dayjs(baseDate).hour(Number(startH.value)).minute(Number(startM.value)).second(0).millisecond(0)
  let end = dayjs(baseDate).hour(Number(endH.value)).minute(Number(endM.value)).second(0).millisecond(0)

  // Если старт позже конца (например 20:22 > 00:23):
  // Конец (00:23) — это дата этой карточки, а старт (20:22) был ВЧЕРА (-1 день)
  if (start.isAfter(end) || start.isSame(end)) {
    start = start.subtract(1, 'day')
  }

  return {
    startTime: start.toISOString(),
    endTime: end.toISOString()
  }
}

// Триггер сохранения
function triggerSave() {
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

// Автоматическое сохранение при клике вне компонента (потере фокуса)
function handleContainerBlur(e: FocusEvent) {
  const container = e.currentTarget as HTMLElement
  const related = e.relatedTarget as Node | null
  // Если фокус ушел за пределы наших 4 клеток — сохраняем
  if (!container.contains(related)) {
    triggerSave()
  }
}

// Масочный ввод с автопереходом
function handleInput(field: 'startH' | 'startM' | 'endH' | 'endM') {
  const isHour = field.endsWith('H')
  let val = ''
  if (field === 'startH') val = startH.value
  if (field === 'startM') val = startM.value
  if (field === 'endH') val = endH.value
  if (field === 'endM') val = endM.value

  val = val.replace(/\D/g, '').slice(0, 2)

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

  // Прыжок в следующую клетку при вводе 2 цифр
  if (val.length === 2) {
    if (field === 'startH') { inputStartM.value?.focus(); inputStartM.value?.select() }
    else if (field === 'startM') { inputEndH.value?.focus(); inputEndH.value?.select() }
    else if (field === 'endH') { inputEndM.value?.focus(); inputEndM.value?.select() }
  }
}

// Клавиши управления
function handleKeydown(field: 'startH' | 'startM' | 'endH' | 'endM', e: KeyboardEvent) {
  if (e.key === 'Enter') {
    e.preventDefault()
    ;(e.target as HTMLInputElement).blur()
    triggerSave()
    return
  }

  const isHour = field.endsWith('H')
  const max = isHour ? 23 : 59

  // Стрелки Вверх/Вниз для изменения чисел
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

  // Backspace переход в прошлую клетку
  if (e.key === 'Backspace') {
    const input = e.target as HTMLInputElement
    if (input.selectionStart === 0 && input.selectionEnd === 0) {
      if (field === 'startM') { inputStartH.value?.focus(); inputStartH.value?.select() }
      else if (field === 'endH') { inputStartM.value?.focus(); inputStartM.value?.select() }
      else if (field === 'endM') { inputEndH.value?.focus(); inputEndH.value?.select() }
    }
  }

  // Стрелки Влево/Вправо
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

const isNextDay = computed(() => {
  const sH = Number(startH.value)
  const sM = Number(startM.value)
  const eH = Number(endH.value)
  const eM = Number(endM.value)
  return eH < sH || (eH === sH && eM < sM)
})

</script>

<template>
  <div class="time-range-cells" @focusout="handleContainerBlur">
    <!-- Клетка 1: Часы старта -->
    <input
      ref="inputStartH"
      v-model="startH"
      type="text"
      inputmode="numeric"
      maxlength="2"
      class="time-cell"
      @input="handleInput('startH')"
      @keydown="handleKeydown('startH', $event)"
      @focus="handleFocus"
    />
    
    <span class="colon">:</span>

    <!-- Клетка 2: Минуты старта -->
    <input
      ref="inputStartM"
      v-model="startM"
      type="text"
      inputmode="numeric"
      maxlength="2"
      class="time-cell"
      @input="handleInput('startM')"
      @keydown="handleKeydown('startM', $event)"
      @focus="handleFocus"
    />

    <span class="dash">–</span>

    <!-- Клетка 3: Часы конца -->
    <input
      ref="inputEndH"
      v-model="endH"
      type="text"
      inputmode="numeric"
      maxlength="2"
      class="time-cell"
      @input="handleInput('endH')"
      @keydown="handleKeydown('endH', $event)"
      @focus="handleFocus"
    />

    <span class="colon">:</span>

    <!-- Клетка 4: Минуты конца -->
    <input
      ref="inputEndM"
      v-model="endM"
      type="text"
      inputmode="numeric"
      maxlength="2"
      class="time-cell"
      @input="handleInput('endM')"
      @keydown="handleKeydown('endM', $event)"
      @focus="handleFocus"
    />

    <span v-if="isNextDay" class="next-day-badge" :title="t('tracker.nextDayBadge')">+1</span>
  </div>
</template>

<style scoped>

.next-day-badge {
  font-size: 0.75rem;
  font-family: var(--mono);
  font-weight: bold;
  color: var(--accent);
  margin-left: 2px;
  user-select: none;
}

.time-range-cells {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

/* Сама визуальная клетка */
.time-cell {
  width: 42px;
  height: 38px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid var(--border);
  border-radius: 5px;
  color: var(--text-h);
  font-family: var(--mono);
  font-size: 1.15rem;
  font-weight: 600;
  text-align: center;
  outline: none;
  padding: 0;
  margin: 0;
  box-sizing: border-box;
  transition: all 0.15s ease;
}

.time-cell:hover {
  border-color: var(--text);
  background: rgba(255, 255, 255, 0.07);
}

.time-cell:focus {
  border-color: var(--accent);
  background: var(--accent-bg);
  box-shadow: 0 0 0 1px var(--accent);
}

.colon {
  color: var(--text);
  font-family: var(--mono);
  font-size: 1.1rem;
  font-weight: bold;
  user-select: none;
}

.dash {
  color: var(--text);
  font-size: 1.1rem;
  margin: 0 4px;
  user-select: none;
}
</style>