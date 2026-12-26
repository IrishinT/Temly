<script setup lang="ts">
import { computed, useAttrs, useSlots } from 'vue'
import BaseButton from './BaseButton.vue'
import { clampNumber, isNumberPasteAllowed } from './numberFieldModel'

const props = withDefaults(defineProps<{
  mode?: 'arrows' | 'stepper' | 'plain'
  fill?: 'dark' | 'light'
  min?: number
  max?: number
  step?: number
  increment?: number
  unit?: string
  showUnit?: boolean
  allowDecimal?: boolean
  ariaLabel?: string
  variant?: 'outlined'
  density?: 'compact'
}>(), {
  mode: 'plain',
  fill: 'dark',
  min: 0,
  step: 1,
  allowDecimal: true,
  variant: 'outlined',
  density: 'compact'
})

defineOptions({ inheritAttrs: false })

const model = defineModel<number | null>({ required: true })
const attrs = useAttrs()
const slots = useSlots()
const forwardedSlotNames = computed(() => Object.keys(slots).filter(name => props.mode !== 'arrows' || name !== 'append-inner'))
const inputValue = computed<string>({
  get: () => model.value == null ? '' : String(model.value),
  set: (raw) => {
    const normalized = raw.trim().replace(',', '.')
    if (!normalized) {
      model.value = null
      return
    }
    const value = Number(normalized)
    if (Number.isFinite(value)) model.value = value
  }
})
const suffix = computed(() => (props.showUnit ?? props.mode !== 'stepper') ? props.unit : undefined)
const rootStyle = computed(() => ({ '--field-fill': `var(--field-fill-${props.fill})` }))
const stepperButtonsDisabled = computed(() => Boolean(attrs.disabled || attrs.readonly))

function commitValue() {
  if (model.value == null) return
  model.value = clampNumber(model.value, props.min, props.max, props.step)
}

function adjust(amount: number) {
  const current = model.value ?? props.min
  model.value = clampNumber(current + amount, props.min, props.max, props.step)
}

function handleKeydown(event: KeyboardEvent) {
  if (event.ctrlKey || event.metaKey || event.altKey || event.key.length !== 1 || /\d/.test(event.key)) return
  const input = event.target as HTMLInputElement
  const allowsDecimal = props.allowDecimal && /^[.,]$/.test(event.key) && !/[.,]/.test(input.value)
  const allowsNegative = props.min < 0 && event.key === '-' && input.selectionStart === 0 && !input.value.includes('-')
  if (!allowsDecimal && !allowsNegative) event.preventDefault()
}

function handleBeforeInput(event: InputEvent) {
  if (!event.inputType.startsWith('insert') || !event.data) return
  if (/^\d+$/.test(event.data)) return
  const input = event.target as HTMLInputElement
  const allowsDecimal = props.allowDecimal && /^[.,]$/.test(event.data) && !/[.,]/.test(input.value)
  const allowsNegative = props.min < 0 && event.data === '-' && input.selectionStart === 0 && !input.value.includes('-')
  if (!allowsDecimal && !allowsNegative) event.preventDefault()
}

function handlePaste(event: ClipboardEvent) {
  const value = event.clipboardData?.getData('text').trim() ?? ''
  if (!isNumberPasteAllowed(value, props.allowDecimal, props.min < 0)) event.preventDefault()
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
      <BaseButton kind="secondary" type="button" aria-label="Уменьшить значение" :disabled="stepperButtonsDisabled" @click="adjust(-(increment ?? step))">−</BaseButton>
      <v-text-field
        v-bind="attrs"
        v-model="inputValue"
        class="form-field"
        :variant="variant"
        :density="density"
        type="number"
        :inputmode="allowDecimal ? 'decimal' : 'numeric'"
        :min="min"
        :max="max"
        :step="step"
        :suffix="suffix"
        :aria-label="ariaLabel"
        hide-details
        @change="commitValue"
        @keydown="handleKeydown"
        @beforeinput="handleBeforeInput"
        @paste="handlePaste"
        @drop.prevent
      >
        <template v-for="slotName in forwardedSlotNames" :key="slotName" #[slotName]="slotProps">
          <slot :name="slotName" v-bind="slotProps ?? {}" />
        </template>
      </v-text-field>
      <BaseButton kind="secondary" type="button" aria-label="Увеличить значение" :disabled="stepperButtonsDisabled" @click="adjust(increment ?? step)">+</BaseButton>
    </template>
    <v-text-field
      v-else
      v-bind="attrs"
      v-model="inputValue"
      class="form-field"
      :variant="variant"
      :density="density"
      type="number"
      :inputmode="allowDecimal ? 'decimal' : 'numeric'"
      :min="min"
      :max="max"
      :step="step"
      :suffix="suffix"
      :aria-label="ariaLabel"
      hide-details
      @change="commitValue"
      @keydown="handleKeydown"
      @beforeinput="handleBeforeInput"
      @paste="handlePaste"
      @drop.prevent
    >
      <template v-if="mode === 'arrows'" #append-inner="slotProps">
        <slot name="append-inner" v-bind="slotProps ?? {}" />
        <span class="number-field__arrows">
          <BaseButton kind="ghost" type="button" size="x-small" icon="mdi-chevron-up" :aria-label="`Увеличить ${ariaLabel ?? 'значение'}`" @click.stop="adjust(increment ?? step)" />
          <BaseButton kind="ghost" type="button" size="x-small" icon="mdi-chevron-down" :aria-label="`Уменьшить ${ariaLabel ?? 'значение'}`" @click.stop="adjust(-(increment ?? step))" />
        </span>
      </template>
      <template v-for="slotName in forwardedSlotNames" :key="slotName" #[slotName]="slotProps">
        <slot :name="slotName" v-bind="slotProps ?? {}" />
      </template>
    </v-text-field>
  </div>
</template>
