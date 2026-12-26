<script setup lang="ts">
import { computed } from 'vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import UiKitNumberField from '@/common/components/UiKitNumberField.vue'
import { CURRENCY_OPTIONS } from '@/modules/workspace/regionMeta'

defineProps<{
  readOnly?: boolean
  invalidTaxId?: boolean
  taxIdError?: string
}>()

const workspaceName = defineModel<string>('workspaceName', { required: true })
const companyName = defineModel<string>('companyName', { required: true })
const taxId = defineModel<string>('taxId', { required: true })
const hourlyRate = defineModel<number | null>('hourlyRate', { required: true })
const workspaceCurrency = defineModel<string>('workspaceCurrency', { required: true })

const currencies = CURRENCY_OPTIONS.map(({ code, symbol }) => ({ value: code, title: `${symbol} ${code}` }))
const currencyUnit = computed(() => `${CURRENCY_OPTIONS.find(({ code }) => code === workspaceCurrency.value)?.symbol ?? ''}/ч`)
</script>

<template>
  <div class="ui-kit-fill-demo d-flex flex-column ga-3">
    <div class="ui-kit-fill-label">Основные настройки</div>
    <UiKitFormControls fill="light">
      <div class="d-flex flex-column ga-1">
        <label for="ui-kit-workspace-name" class="ui-kit-fill-label">Название пространства</label>
        <v-text-field id="ui-kit-workspace-name" v-model="workspaceName" hide-details :readonly="readOnly" />
      </div>
      <div class="ui-kit-number-demo">
        <v-row dense>
          <v-col cols="12" sm="8">
            <div class="d-flex flex-column ga-1">
              <label for="ui-kit-workspace-hourly-rate" class="ui-kit-fill-label">Почасовая ставка</label>
              <UiKitNumberField
                id="ui-kit-workspace-hourly-rate"
                v-model="hourlyRate"
                mode="stepper"
                fill="light"
                aria-label="Почасовая ставка"
                :max="1_000_000"
                :step="0.01"
                :increment="50"
                :unit="currencyUnit"
                show-unit
                :readonly="readOnly"
              />
            </div>
          </v-col>
          <v-col cols="12" sm="4">
            <div class="d-flex flex-column ga-1">
              <label for="ui-kit-workspace-currency" class="ui-kit-fill-label">Валюта</label>
              <v-select id="ui-kit-workspace-currency" v-model="workspaceCurrency" :items="currencies" item-title="title" item-value="value" hide-details :readonly="readOnly" />
            </div>
          </v-col>
        </v-row>
      </div>
      <v-divider />
      <div class="ui-kit-fill-label">Реквизиты компании</div>
      <div class="d-flex flex-column ga-1">
        <label for="ui-kit-workspace-company-name" class="ui-kit-fill-label">Название компании</label>
        <v-text-field id="ui-kit-workspace-company-name" v-model="companyName" hide-details :readonly="readOnly" />
      </div>
      <div class="d-flex flex-column ga-1">
        <label for="ui-kit-workspace-tax-id" class="ui-kit-fill-label">ИНН</label>
        <v-text-field
          id="ui-kit-workspace-tax-id"
          v-model="taxId"
          :hide-details="invalidTaxId ? 'auto' : true"
          :readonly="readOnly"
          :error="invalidTaxId"
          :error-messages="invalidTaxId && taxIdError ? [taxIdError] : []"
        />
      </div>
    </UiKitFormControls>
  </div>
</template>
