<script setup lang="ts">
import { ref, watch, inject } from 'vue'
import type { Ref } from 'vue'
import type { SuggestedTask } from '@/modules/tracker/types'
import { hexToRgba, isPaletteColor } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { getVuetifyRaw } from '@/common/utils/vuetifyItems'

const props = withDefaults(
  defineProps<{
    modelValue: string | null | undefined
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
  }>(),
  {
    modelValue: '',
    density: 'compact',
    placeholder: 'Над чем вы работаете?'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'save', value: string): void
  (e: 'task-selected', task: SuggestedTask): void
}>()

const recentTasks = inject<Ref<SuggestedTask[]>>('recentTasks', ref([]))
const getEntityColor = useEntityColor()
const internalValue = ref<string | SuggestedTask | null>(props.modelValue || null)

watch(
  () => props.modelValue,
  (newVal) => {
    internalValue.value = newVal || null
  }
)

function safeColor(colorObj: unknown): string {
  if (!colorObj) return 'var(--ui-kit-text-secondary)'
  if (typeof colorObj === 'string' && colorObj.startsWith('#')) return colorObj
  return getEntityColor(isPaletteColor(colorObj) ? colorObj : null)
}

function onInput() {
  const val = typeof internalValue.value === 'string'
    ? internalValue.value
    : internalValue.value?.rawDescription || ''

  emit('update:modelValue', val)
  emit('change', val)
}

function onModelUpdate(val: string | SuggestedTask | null) {
  if (val !== null && typeof val === 'object' && 'rawDescription' in val) {
    internalValue.value = val.rawDescription || null
    emit('update:modelValue', val.rawDescription)
    emit('change', val.rawDescription)
    emit('task-selected', val)
  } else {
    const strVal = typeof val === 'string' ? val : ''
    internalValue.value = strVal || null
    emit('update:modelValue', strVal)
    emit('change', strVal)
  }
}

function onBlur() {
  const val = typeof internalValue.value === 'string'
    ? internalValue.value
    : internalValue.value?.rawDescription || ''
  emit('save', val)
}

function onKeyDown(e: KeyboardEvent) {
  if (e.key === 'Enter') {
    ;(e.target as HTMLInputElement).blur()
  }
}

function getTask(item: unknown): SuggestedTask {
  return getVuetifyRaw<SuggestedTask>(item)
}

</script>

<template>
  <v-combobox
    v-model="internalValue"
    :items="recentTasks"
    item-title="rawDescription"
    return-object
    :placeholder="placeholder"
    :density="density"
    variant="outlined"
    hide-details
    hide-no-data
    menu-icon=""
    class="description-input-field"
    :menu-props="{ maxWidth: 0 }"
    @input="onInput"
    @update:model-value="onModelUpdate"
    @blur="onBlur"
    @keydown="onKeyDown"
  >
    <template #item="{ props: itemProps, item }">
      <v-list-item v-bind="{ ...itemProps, title: undefined }" class="px-4 pt-2.5 pb-3 suggestion-item">
        <div class="d-flex flex-column w-100 min-w-0 ga-1">

          <!-- Описание и Проект -->
          <div class="d-flex align-center justify-space-between ga-3 w-100 min-w-0">
            <span class="task-description font-weight-medium text-truncate flex-grow-1 min-w-0">
              {{ getTask(item).rawDescription }}
            </span>

            <span v-if="getTask(item).projectName" class="d-inline-flex align-center flex-shrink-0 min-w-0 project-inline">
              <v-icon icon="mdi-folder-outline" size="16" class="mr-1 text-medium-emphasis flex-shrink-0" />

              <span
                v-if="getTask(item).clientName"
                class="font-weight-bold text-truncate client-name"
                :style="{ color: safeColor(getTask(item).clientColor) }"
              >
                {{ getTask(item).clientName }}
              </span>

              <span v-if="getTask(item).clientName" class="text-medium-emphasis mx-1 opacity-50 flex-shrink-0">/</span>

              <span class="text-h font-weight-medium text-truncate project-name">
                {{ getTask(item).projectName }}
              </span>
            </span>
          </div>

          <!-- Теги -->
          <div
            v-if="getTask(item).tags && getTask(item).tags.length"
            class="d-flex align-center flex-wrap ga-2 mt-1.5 mb-1"
          >
            <div
              v-for="tag in getTask(item).tags"
              :key="tag.id"
              class="d-inline-flex align-center px-2 rounded tag-badge ui-kit-entity-tag"
              :style="{
                backgroundColor: hexToRgba(safeColor(tag.color), 0.15),
                color: safeColor(tag.color)
              }"
            >
              <v-icon icon="mdi-tag" size="11" class="mr-1 opacity-70 flex-shrink-0" />
              <span class="text-truncate font-weight-bold tag-name">{{ tag.name }}</span>
            </div>
          </div>

        </div>
      </v-list-item>
    </template>
  </v-combobox>
</template>

<style scoped>
.description-input-field :deep(.v-field) {
  background-color: var(--ui-kit-surface) !important;
  border-radius: 8px;
  font-size: 0.95rem;
  color: var(--ui-kit-text-primary);
  font-weight: 500;
}

.description-input-field :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.description-input-field :deep(.v-field:hover .v-field__outline) {
  --v-field-border-opacity: 0.5;
}

.description-input-field :deep(.v-field--focused .v-field__outline) {
  --v-field-border-opacity: 1;
}

.suggestion-item {
  border-bottom: 1px solid var(--ui-kit-border);
  transition: background-color 0.15s ease;
}
.suggestion-item:last-child {
  border-bottom: none;
}

.task-description {
  font-size: 1rem;
  color: var(--ui-kit-text-primary);
  letter-spacing: 0.01em;
}

.project-inline {
  font-size: 0.88rem;
  line-height: 1.2;
}

.client-name {
  max-width: 260px;
}

.project-name {
  max-width: 260px;
}

.text-h { color: var(--ui-kit-text-primary); }

.tag-badge {
  height: 22px;
  line-height: normal;
}

.tag-name {
  font-size: 0.74rem;
  line-height: 1.2;
  padding-bottom: 1px;
  max-width: 140px;
}
</style>
