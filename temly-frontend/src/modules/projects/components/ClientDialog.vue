<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import { CURRENCY_OPTIONS } from '@/modules/workspace/regionMeta'
import type { PaletteColor } from '@/common/types/colors'
import type { ClientResponse, CreateClientRequest } from '@/modules/projects/types'
import { PALETTE_MAP } from '@/common/utils/colors'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = withDefaults(defineProps<{
  modelValue: boolean
  client?: ClientResponse | null
  loading?: boolean
  error?: string
  uiKitDemo?: boolean
}>(), { uiKitDemo: false })

const emit = defineEmits<{
  (e: 'update:modelValue', val: boolean): void
  (e: 'save', payload: CreateClientRequest): void
  (e: 'clear-error'): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const hourlyRateUnit = computed(() => {
  const currencyCode = workspaceStore.currentWorkspace?.currencyCode ?? 'RUB'
  const symbol = CURRENCY_OPTIONS.find(currency => currency.code === currencyCode)?.symbol ?? currencyCode
  return `${symbol}/ч`
})

const name = ref('')
const notes = ref('')
const color = ref<PaletteColor>('COLOR_01')
// input type="number" отдаёт число или пустую строку
const hourlyRate = ref<number | string>('')

// Ставку видят RATES_VIEW, меняют RATES_MANAGE. Пусто — ставка пространства
const hourlyRateValid = computed(() => {
  const raw = String(hourlyRate.value ?? '').trim()
  return raw === '' || /^\d{1,10}(\.\d{1,2})?$/.test(raw)
})

function adjustHourlyRate(amount: number) {
  const current = Number(hourlyRate.value) || 0
  hourlyRate.value = Math.max(0, Math.min(9_999_999_999.99, Number((current + amount).toFixed(2))))
}

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      emit('clear-error')
      if (props.client) {
        name.value = props.client.name
        notes.value = props.client.notes || ''
        color.value = props.client.color
        hourlyRate.value = props.client.hourlyRate?.toString() ?? ''
      } else {
        name.value = ''
        notes.value = ''
        hourlyRate.value = ''
        const paletteKeys = Object.keys(PALETTE_MAP) as PaletteColor[]
        const randomColor = paletteKeys[Math.floor(Math.random() * paletteKeys.length)]
        color.value = randomColor
      }
    }
  }
)

function handleSave() {
  if (!name.value.trim() || !hourlyRateValid.value) return
  // Без права RATES_VIEW ставку не показываем, поэтому отправляем сохранённую (у таких ролей она null)
  const raw = String(hourlyRate.value ?? '').trim()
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
    <UiKitDialogFrame
      :ui-kit="props.uiKitDemo"
      variant="form"
      :class="['bg-surface border rounded-xl pa-3', props.uiKitDemo && 'ui-kit-client-dialog']"
      :header-class="props.uiKitDemo ? 'pt-4 px-5 text-h6' : 'pt-4 px-5 text-h6 font-weight-bold'"
      content-class="px-5 pt-3 pb-5 d-flex flex-column ga-5"
      :actions-class="`px-5 pb-4 pt-0 d-flex ga-3 ${props.uiKitDemo ? 'ui-kit-client-dialog-actions ui-kit-balanced-form-actions' : 'justify-end'}`"
    >
      <template #header>
        {{ client ? t('clients.editClient') : t('clients.newClient') }}
      </template>

      <template #content>
        <div>
          <label :class="['d-block mb-2', props.uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">{{ t('clients.nameLabel') }}</label>
          <v-text-field
            v-if="props.uiKitDemo"
            v-model="name"
            class="ui-kit-report-field"
            density="compact"
            variant="outlined"
            :placeholder="t('clients.namePlaceholder')"
            hide-details
            autofocus
            @update:model-value="emit('clear-error')"
            @keydown.enter="handleSave"
          />
          <input v-else v-model="name" type="text" :placeholder="t('clients.namePlaceholder')" class="custom-input" autofocus @input="emit('clear-error')" @keydown.enter="handleSave" />
          <div v-if="error" class="text-error text-caption mt-1">{{ error }}</div>
        </div>

        <div>
          <label :class="['d-block mb-2', props.uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">{{ t('clients.notesLabel') }}</label>
          <v-textarea v-if="props.uiKitDemo" v-model="notes" class="ui-kit-report-field" density="compact" variant="outlined" rows="4" :placeholder="t('clients.notesPlaceholder')" hide-details />
          <textarea v-else v-model="notes" :placeholder="t('clients.notesPlaceholder')" class="custom-textarea"></textarea>
        </div>

        <div v-if="workspaceStore.canViewRates">
          <label :class="['d-block mb-2', props.uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">{{ t('clients.hourlyRateLabel') }}</label>
          <v-text-field v-if="props.uiKitDemo" v-model="hourlyRate" class="ui-kit-report-field" density="compact" variant="outlined" type="number" min="0" step="0.01" :suffix="hourlyRateUnit" :placeholder="t('clients.hourlyRatePlaceholder')" :disabled="!workspaceStore.canManageRates" hide-details @keydown.enter="handleSave">
            <template #append-inner>
              <span class="ui-kit-stepper-arrows">
                <v-btn type="button" icon="mdi-chevron-up" size="x-small" variant="text" class="ui-kit-ghost-action" :disabled="!workspaceStore.canManageRates" :aria-label="t('common.increaseValue')" @click.stop="adjustHourlyRate(50)" />
                <v-btn type="button" icon="mdi-chevron-down" size="x-small" variant="text" class="ui-kit-ghost-action" :disabled="!workspaceStore.canManageRates" :aria-label="t('common.decreaseValue')" @click.stop="adjustHourlyRate(-50)" />
              </span>
            </template>
          </v-text-field>
          <input v-else v-model="hourlyRate" type="number" min="0" step="0.01" class="custom-input" :placeholder="t('clients.hourlyRatePlaceholder')" :disabled="!workspaceStore.canManageRates" @keydown.enter="handleSave" />
          <div v-if="!hourlyRateValid" class="text-error text-caption mt-1">{{ t('clients.hourlyRateInvalid') }}</div>
          <div v-else :class="[props.uiKitDemo ? 'ui-type-secondary ui-kit-secondary-copy' : 'text-caption text-medium-emphasis', 'mt-1']">{{ t('clients.hourlyRateHint') }}</div>
        </div>

        <div>
          <label :class="['d-block mb-3', props.uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">{{ t('clients.colorLabel') }}</label>
          <ColorPickerPalette v-model="color" />
        </div>
      </template>

      <template #actions>
        <v-btn :variant="props.uiKitDemo ? 'tonal' : 'text'" :class="['text-none px-4', props.uiKitDemo ? ['ui-kit-secondary-action', 'ui-kit-secondary-neutral', 'ui-kit-confirm-cancel'] : 'font-weight-medium']" :disabled="loading" @click="emit('update:modelValue', false)">
          {{ t('common.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          :class="['text-none px-6 rounded-lg', props.uiKitDemo ? ['ui-kit-primary-action', 'ui-kit-confirm-action'] : 'font-weight-bold']"
          :loading="loading"
          :disabled="!name.trim() || !hourlyRateValid"
          @click="handleSave"
        >
          {{ t('common.save') }}
        </v-btn>
      </template>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.custom-input {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
}
.custom-input:focus { border-color: var(--ui-kit-primary); }

.custom-textarea {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
  resize: none;
  height: 120px;
  overflow-y: auto;
}
.custom-textarea:focus { border-color: var(--ui-kit-primary); }
.text-error { color: #ef4444 !important; }
</style>
