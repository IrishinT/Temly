<script setup lang="ts">
import { ref, watch, inject } from 'vue'
import type { Ref } from 'vue'
import type { SuggestedTask } from '@/modules/tracker/types'
import { getPaletteColorHex, hexToRgba } from '@/common/utils/colors'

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
const internalValue = ref<string | SuggestedTask | null>(props.modelValue || null)

watch(
  () => props.modelValue,
  (newVal) => {
    internalValue.value = newVal || null
  }
)

function safeColor(colorObj: any): string {
  if (!colorObj) return 'var(--text-medium-emphasis)'
  if (typeof colorObj === 'string' && colorObj.startsWith('#')) return colorObj
  return getPaletteColorHex(colorObj) 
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

function getTask(item: any): SuggestedTask {
  return item?.raw ?? item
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
    :menu-props="{ width: 720, minWidth: 720, maxWidth: 720 }"
    @input="onInput"
    @update:model-value="onModelUpdate"
    @blur="onBlur"
    @keydown="onKeyDown"
  >
    <template #item="{ props: itemProps, item }">
      <v-list-item v-bind="{ ...itemProps, title: undefined }" class="px-3 py-2 suggestion-item">
        <div class="d-flex flex-column w-100 min-w-0">
          
          <!-- СТРОКА 1: Описание и Проект строго в одну строку, с троеточиями -->
          <div class="d-flex align-center ga-3 w-100 min-w-0">
            <!-- Описание задачи (тянется и обрезается троеточием) -->
            <span class="task-description font-weight-medium text-truncate flex-grow-1 min-w-0">
              {{ getTask(item).rawDescription }}
            </span>

            <!-- Проект (прижат рядом, не сжимается до нуля, названия обрезаются) -->
            <span v-if="getTask(item).projectName" class="d-inline-flex align-center flex-shrink-0 min-w-0 project-inline">
              <v-icon icon="mdi-folder-outline" size="14" class="mr-1 text-medium-emphasis flex-shrink-0" />
              
              <!-- Имя клиента -->
              <span 
                v-if="getTask(item).clientName" 
                class="font-weight-bold text-truncate client-name" 
                :style="{ color: safeColor(getTask(item).clientColor) }"
              >
                {{ getTask(item).clientName }}
              </span>
              
              <span v-if="getTask(item).clientName" class="text-medium-emphasis mx-1 opacity-50 flex-shrink-0">/</span>
              
              <!-- Имя проекта -->
              <span class="text-h font-weight-medium text-truncate project-name">
                {{ getTask(item).projectName }}
              </span>
            </span>
          </div>

          <!-- СТРОКА 2: Только теги иконками -->
          <div 
            v-if="getTask(item).tags && getTask(item).tags.length" 
            class="d-flex align-center flex-wrap ga-1.5 mt-1"
          >
            <v-icon
              v-for="tag in getTask(item).tags"
              :key="tag.id"
              icon="mdi-tag"
              size="14"
              :style="{ color: safeColor(tag.color) }"
              :title="tag.name"
            />
          </div>

        </div>
      </v-list-item>
    </template>
  </v-combobox>
</template>

<style scoped>
.description-input-field :deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 8px;
  font-size: 0.95rem;
  color: var(--text-h);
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

/* Разделитель между задачами */
.suggestion-item {
  border-bottom: 1px solid var(--border);
}
.suggestion-item:last-child {
  border-bottom: none;
}

/* Описание задачи: нормальный читаемый шрифт */
.task-description {
  font-size: 0.92rem;
  color: var(--text-h);
}

/* Проект: комфортный читаемый размер */
.project-inline {
  font-size: 0.82rem;
  line-height: 1.2;
}

/* Ограничиваем длину клиента и проекта, чтобы длинные имена ставили ... */
.client-name {
  max-width: 140px;
}

.project-name {
  max-width: 140px;
}

.text-h { color: var(--text-h); }
</style>