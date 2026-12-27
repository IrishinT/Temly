<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import NumberField from '@/common/components/NumberField.vue'
import { CURRENCY_OPTIONS } from '../regionMeta'
import { HOURLY_RATE_MAX, isHourlyRateValid } from '../hourlyRate'

const props = withDefaults(defineProps<{
  currencyLabel: string
  rateLabel: string
  rateError?: string
  rateHint?: string
  currencyDisabled?: boolean
  rateDisabled?: boolean
  readonly?: boolean
}>(), { currencyDisabled: false, rateDisabled: false, readonly: false })

const currency = defineModel<string>('currency', { required: true })
const hourlyRate = defineModel<number | null>('hourlyRate', { required: true })
const { t } = useI18n()
const currencies = CURRENCY_OPTIONS.map(({ code, symbol }) => ({ value: code, title: `${symbol} ${code}` }))
const currencyUnit = computed(() => `${CURRENCY_OPTIONS.find(({ code }) => code === currency.value)?.symbol ?? ''}/ч`)
const rateError = computed(() => props.rateError ?? (isHourlyRateValid(String(hourlyRate.value ?? '')) ? undefined : t('settings.hourlyRateInvalid')))
</script>

<template>
  <v-row density="compact">
    <v-col cols="12" sm="8">
      <label class="d-block ui-kit-fill-label mb-1">{{ props.rateLabel }}</label>
      <NumberField v-model="hourlyRate" mode="stepper" fill="light" :aria-label="props.rateLabel" :unit="currencyUnit" show-unit :disabled="props.rateDisabled" :readonly="props.readonly" :min="0" :max="HOURLY_RATE_MAX" :max-integer-digits="6" :precision="2" :step="0.01" :increment="100" :snap-on-change="false" :error="Boolean(rateError)" />
      <p v-if="rateError" class="text-caption text-error mt-1 mb-0">{{ rateError }}</p>
      <p v-else-if="props.rateHint" class="text-caption text-medium-emphasis mt-1 mb-0">{{ props.rateHint }}</p>
    </v-col>
    <v-col cols="12" sm="4">
      <label class="d-block ui-kit-fill-label mb-1">{{ props.currencyLabel }}</label>
      <v-select v-model="currency" :items="currencies" item-title="title" item-value="value" :disabled="props.currencyDisabled" :readonly="props.readonly" hide-details />
    </v-col>
  </v-row>
</template>
