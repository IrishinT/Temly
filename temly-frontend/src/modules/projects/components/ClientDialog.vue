<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import FormControls from '@/common/components/FormControls.vue'
import NumberField from '@/common/components/NumberField.vue'
import { CURRENCY_OPTIONS } from '@/modules/workspace/regionMeta'
import type { PaletteColor } from '@/common/types/colors'
import type { ClientResponse, CreateClientRequest } from '@/modules/projects/types'
import { ENTITY_PALETTE } from '@/common/ui/entityPalette'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useWorkspaceSettings } from '@/modules/workspace/composables/useWorkspaceSettings'
import { HOURLY_RATE_MAX, isHourlyRateValid } from '@/modules/workspace/hourlyRate'

const props = defineProps<{
  modelValue: boolean
  client?: ClientResponse | null
  loading?: boolean
  error?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: boolean): void
  (e: 'save', payload: CreateClientRequest): void
  (e: 'clear-error'): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { data: workspaceSettings } = useWorkspaceSettings()
const hourlyRateUnit = computed(() => {
  const currencyCode = workspaceSettings.value?.currencyCode ?? 'RUB'
  const symbol = CURRENCY_OPTIONS.find(currency => currency.code === currencyCode)?.symbol ?? currencyCode
  return `${symbol}/ч`
})

const name = ref('')
const notes = ref('')
const color = ref<PaletteColor>('COLOR_01')
// input type="number" отдаёт число или пустую строку
const hourlyRate = ref<number | null>(null)

// Ставку видят RATES_VIEW, меняют RATES_MANAGE. Пусто — ставка пространства
const hourlyRateValid = computed(() => {
  const raw = hourlyRate.value == null ? '' : String(hourlyRate.value)
  return isHourlyRateValid(raw)
})

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      emit('clear-error')
      if (props.client) {
        name.value = props.client.name
        notes.value = props.client.notes || ''
        color.value = props.client.color
        hourlyRate.value = props.client.hourlyRate
      } else {
        name.value = ''
        notes.value = ''
        hourlyRate.value = null
        const paletteKeys = Object.keys(ENTITY_PALETTE) as PaletteColor[]
        const randomColor = paletteKeys[Math.floor(Math.random() * paletteKeys.length)]
        color.value = randomColor
      }
    }
  }
)

function handleSave() {
  if (!name.value.trim() || !hourlyRateValid.value) return
  // Без права RATES_VIEW ставку не показываем, поэтому отправляем сохранённую (у таких ролей она null)
  const raw = hourlyRate.value == null ? '' : String(hourlyRate.value)
  const rateValue = workspaceStore.canViewRates
    ? (raw === '' ? null : Number(raw))
    : (props.client?.hourlyRate ?? null)
  emit('save', {
    name: name.value.trim(),
    notes: notes.value.trim() || null,
    color: color.value,
    hourlyRate: rateValue
  })
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="540" @update:model-value="emit('update:modelValue', $event)">
    <DialogFrame variant="form" class="rounded-xl pa-3" header-class="pt-4 px-5 text-h6" content-class="px-5 pt-3 pb-5 d-flex flex-column ga-5" actions-class="px-5 pb-4 pt-0">
      <template #header>
        {{ client ? t('clients.editClient') : t('clients.newClient') }}
      </template>

      <template #content>
        <FormControls fill="light">
          <div>
            <label class="form-field-label d-block mb-2">{{ t('clients.nameLabel') }}</label>
            <v-text-field v-model="name" class="form-field" density="compact" variant="outlined" :placeholder="t('clients.namePlaceholder')" :maxlength="100" :error="!!error" hide-details autofocus @update:model-value="emit('clear-error')" @keydown.enter="handleSave" />
            <p v-if="error" class="text-error text-caption mt-1 mb-0">{{ error }}</p>
          </div>

          <div>
            <label class="form-field-label d-block mb-2">{{ t('clients.notesLabel') }}</label>
            <v-textarea v-model="notes" class="form-field" density="compact" variant="outlined" rows="4" :placeholder="t('clients.notesPlaceholder')" :maxlength="2000" hide-details />
          </div>

          <div v-if="workspaceStore.canViewRates">
            <label class="form-field-label d-block mb-2">{{ t('clients.hourlyRateLabel') }}</label>
            <NumberField v-model="hourlyRate" mode="arrows" fill="light" :min="0" :max="HOURLY_RATE_MAX" :max-integer-digits="6" :precision="2" :step="0.01" :increment="100" :allow-decimal="true" :snap-on-change="false" :unit="hourlyRateUnit" show-unit :aria-label="t('clients.hourlyRateLabel')" :error="!hourlyRateValid" :disabled="!workspaceStore.canManageRates" @keydown.enter="handleSave" />
            <p v-if="!hourlyRateValid" class="text-error text-caption mt-1 mb-0">{{ t('clients.hourlyRateInvalid') }}</p>
            <p v-else class="text-caption text-medium-emphasis mt-1 mb-0">{{ t('clients.hourlyRateHint') }}</p>
          </div>

          <div>
            <label class="form-field-label d-block mb-3">{{ t('clients.colorLabel') }}</label>
            <ColorPickerPalette v-model="color" />
          </div>
        </FormControls>
      </template>

      <template #actions>
        <DialogActions layout="form">
          <BaseButton kind="secondary" intent="cancel" :disabled="loading" @click="emit('update:modelValue', false)">{{ t('common.cancel') }}</BaseButton>
          <BaseButton kind="primary" intent="confirm" :loading="loading" :disabled="!name.trim() || !hourlyRateValid" @click="handleSave">{{ t('common.save') }}</BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>
