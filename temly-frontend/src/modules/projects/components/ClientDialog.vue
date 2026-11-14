<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import type { PaletteColor } from '@/common/types/colors'
import type { ClientResponse, CreateClientRequest } from '@/modules/projects/types'
import { PALETTE_MAP } from '@/common/utils/colors'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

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
    <v-card class="bg-surface border rounded-xl pa-3">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold">
        {{ client ? t('clients.editClient') : t('clients.newClient') }}
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-5 d-flex flex-column ga-5">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">{{ t('clients.nameLabel') }}</label>
          <input
            v-model="name"
            type="text"
            :placeholder="t('clients.namePlaceholder')"
            class="custom-input"
            autofocus
            @input="emit('clear-error')"
            @keydown.enter="handleSave"
          />
          <div v-if="error" class="text-error text-caption mt-1">{{ error }}</div>
        </div>

        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">{{ t('clients.notesLabel') }}</label>
          <textarea
            v-model="notes"
            :placeholder="t('clients.notesPlaceholder')"
            class="custom-textarea"
          ></textarea>
        </div>

        <div v-if="workspaceStore.canViewRates">
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">{{ t('clients.hourlyRateLabel') }}</label>
          <input
            v-model="hourlyRate"
            type="number"
            min="0"
            step="0.01"
            class="custom-input"
            :placeholder="t('clients.hourlyRatePlaceholder')"
            :disabled="!workspaceStore.canManageRates"
            @keydown.enter="handleSave"
          />
          <div v-if="!hourlyRateValid" class="text-error text-caption mt-1">{{ t('clients.hourlyRateInvalid') }}</div>
          <div v-else class="text-caption text-medium-emphasis mt-1">{{ t('clients.hourlyRateHint') }}</div>
        </div>

        <div>
          <label class="d-block text-caption text-medium-emphasis mb-3 font-weight-medium">{{ t('clients.colorLabel') }}</label>
          <ColorPickerPalette v-model="color" />
        </div>
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-0 d-flex justify-end ga-3">
        <v-btn variant="text" class="text-none font-weight-medium px-4" :disabled="loading" @click="emit('update:modelValue', false)">
          {{ t('common.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          class="text-none font-weight-bold px-6 rounded-lg"
          :loading="loading"
          :disabled="!name.trim() || !hourlyRateValid"
          @click="handleSave"
        >
          {{ t('common.save') }}
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.custom-input {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}
.custom-input:focus { border-color: var(--accent); }

.custom-textarea {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
  resize: none;
  height: 120px;
  overflow-y: auto;
}
.custom-textarea:focus { border-color: var(--accent); }
.text-error { color: #ef4444 !important; }
</style>
