<script setup lang="ts">
import FormControls from '@/common/components/FormControls.vue'
import WorkspaceRateFields from '@/modules/workspace/components/WorkspaceRateFields.vue'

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
</script>

<template>
  <div class="ui-kit-fill-demo d-flex flex-column ga-3">
    <div class="ui-kit-fill-label">Основные настройки</div>
    <FormControls fill="light">
      <div class="d-flex flex-column ga-1">
        <label for="ui-kit-workspace-name" class="ui-kit-fill-label">Название пространства</label>
        <v-text-field id="ui-kit-workspace-name" v-model="workspaceName" hide-details :readonly="readOnly" />
      </div>
      <WorkspaceRateFields
        v-model:hourly-rate="hourlyRate"
        v-model:currency="workspaceCurrency"
        rate-label="Почасовая ставка"
        currency-label="Валюта"
        :max="1_000_000"
        :readonly="readOnly"
      />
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
    </FormControls>
  </div>
</template>
