<script setup lang="ts">
import { computed, ref, useAttrs, useSlots, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from './BaseButton.vue'
import { clampNumber, isNumberInputAllowed } from './numberFieldModel'

const props = withDefaults(defineProps<{
  mode?: 'arrows' | 'stepper' | 'plain'
  fill?: 'dark' | 'light'
  min?: number
  max?: number
  maxIntegerDigits?: number
  precision?: number
  step?: number
  increment?: number
  unit?: string
  showUnit?: boolean
  allowDecimal?: boolean
  snapOnChange?: boolean
  ariaLabel?: string
  variant?: 'outlined'
  density?: 'compact'
}>(), {
  mode: 'plain',
  fill: 'dark',
  min: 0,
  step: 1,
  allowDecimal: true,
  snapOnChange: true,
  variant: 'outlined',
  density: 'compact'
})

const { t } = useI18n()
defineOptions({ inheritAttrs: false })

const model = defineModel<number | null>({ required: true })
const attrs = useAttrs()
const slots = useSlots()
const inputValue = ref(model.value == null ? '' : String(model.value))
const inputFocused = ref(false)
const forwardedSlotNames = computed(() => Object.keys(slots).filter(name => props.mode !== 'arrows' || name !== 'append-inner'))
const suffix = computed(() => (props.showUnit ?? props.mode !== 'stepper') ? props.unit : undefined)
const rootStyle = computed(() => ({ '--field-fill': `var(--field-fill-${props.fill})` }))
const stepperButtonsDisabled = computed(() => Boolean(attrs.disabled || attrs.readonly))

watch(model, value => {
  if (!inputFocused.value) inputValue.value = value == null ? '' : String(value)
})

function valueIsAllowed(value: string) {
  return isNumberInputAllowed(value, {
    allowDecimal: props.allowDecimal,
    allowNegative: props.min < 0,
    max: props.max,
    maxIntegerDigits: props.maxIntegerDigits,
    precision: props.precision
  })
}

function insertCandidate(input: HTMLInputElement, inserted: string) {
  const start = input.selectionStart ?? input.value.length
  const end = input.selectionEnd ?? start
  return input.value.slice(0, start) + inserted + input.value.slice(end)
}

function updateInput(raw: string) {
  if (!valueIsAllowed(raw)) return
  inputValue.value = raw
  const normalized = raw.trim().replace(',', '.')
  if (!normalized) model.value = null
  else if (/^-?(?:\d+(?:\.\d*)?|\.\d+)$/.test(normalized)) model.value = Number(normalized)
}

function commitValue() {
  if (model.value != null) model.value = clampNumber(model.value, props.min, props.max, props.step)
  inputValue.value = model.value == null ? '' : String(model.value)
}

function adjust(amount: number) {
  const current = model.value ?? props.min
  model.value = clampNumber(current + amount, props.min, props.max, props.step)
  inputValue.value = model.value == null ? '' : String(model.value)
}

function handleKeydown(event: KeyboardEvent) {
  if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
    event.preventDefault()
    adjust((event.key === 'ArrowUp' ? 1 : -1) * (props.increment ?? props.step))
    return
  }
  if (event.ctrlKey || event.metaKey || event.altKey || event.key.length !== 1 || /\d/.test(event.key)) return
  const input = event.target as HTMLInputElement
  const candidate = insertCandidate(input, event.key)
  const allowsNegative = props.min < 0 && event.key === '-' && candidate.startsWith('-')
  if (!allowsNegative && !valueIsAllowed(candidate)) event.preventDefault()
}

function handleBeforeInput(event: InputEvent) {
  if (!event.inputType.startsWith('insert') || !event.data) return
  const input = event.target as HTMLInputElement
  if (!valueIsAllowed(insertCandidate(input, event.data))) event.preventDefault()
}

function handlePaste(event: ClipboardEvent) {
  const input = event.target as HTMLInputElement
  const value = event.clipboardData?.getData('text') ?? ''
  if (!valueIsAllowed(insertCandidate(input, value))) event.preventDefault()
}

function handleBlur() {
  inputFocused.value = false
  if (props.snapOnChange) commitValue()
  inputValue.value = model.value == null ? '' : String(model.value)
}
</script>

<template>
  <div
    :class="[
      'number-field',
      `number-field--${mode}`,
      mode === 'stepper' && 'number-field--stepper',
      mode === 'plain' && 'number-field--plain',
      attrs.class
    ]"
    :style="rootStyle"
  >
    <template v-if="mode === 'stepper'">
      <v-tooltip :text="t('common.decreaseValue')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="secondary" type="button" :aria-label="t('common.decreaseValue')" :disabled="stepperButtonsDisabled" @click="adjust(-(increment ?? step))">−</BaseButton></template></v-tooltip>
      <v-text-field
        v-bind="attrs"
        :model-value="inputValue"
        class="form-field"
        :variant="variant"
        :density="density"
        type="text"
        :inputmode="allowDecimal ? 'decimal' : 'numeric'"
        :suffix="suffix"
        :aria-label="ariaLabel"
        hide-details
        @focus="inputFocused = true"
        @update:model-value="updateInput"
        @blur="handleBlur"
        @keydown="handleKeydown"
        @beforeinput="handleBeforeInput"
        @paste="handlePaste"
        @drop.prevent
      >
        <template v-for="slotName in forwardedSlotNames" :key="slotName" #[slotName]="slotProps">
          <slot :name="slotName" v-bind="slotProps ?? {}" />
        </template>
      </v-text-field>
      <v-tooltip :text="t('common.increaseValue')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="secondary" type="button" :aria-label="t('common.increaseValue')" :disabled="stepperButtonsDisabled" @click="adjust(increment ?? step)">+</BaseButton></template></v-tooltip>
    </template>
    <v-text-field
      v-else
      v-bind="attrs"
      :model-value="inputValue"
      class="form-field"
      :variant="variant"
      :density="density"
      type="text"
      :inputmode="allowDecimal ? 'decimal' : 'numeric'"
      :suffix="suffix"
      :aria-label="ariaLabel"
      hide-details
      @focus="inputFocused = true"
      @update:model-value="updateInput"
      @blur="handleBlur"
      @keydown="handleKeydown"
      @beforeinput="handleBeforeInput"
      @paste="handlePaste"
      @drop.prevent
    >
      <template v-if="mode === 'arrows'" #append-inner="slotProps">
        <slot name="append-inner" v-bind="slotProps ?? {}" />
        <span class="number-field__arrows">
          <v-tooltip :text="t('common.increaseValue')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" type="button" size="x-small" icon="mdi-chevron-up" :disabled="stepperButtonsDisabled" :aria-label="t('common.increaseValue')" @click.stop="adjust(increment ?? step)" /></template></v-tooltip>
          <v-tooltip :text="t('common.decreaseValue')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" type="button" size="x-small" icon="mdi-chevron-down" :disabled="stepperButtonsDisabled" :aria-label="t('common.decreaseValue')" @click.stop="adjust(-(increment ?? step))" /></template></v-tooltip>
        </span>
      </template>
      <template v-for="slotName in forwardedSlotNames" :key="slotName" #[slotName]="slotProps">
        <slot :name="slotName" v-bind="slotProps ?? {}" />
      </template>
    </v-text-field>
  </div>
</template>
