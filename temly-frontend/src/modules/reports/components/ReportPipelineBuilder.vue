<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { ReportDimension } from '../types'

const props = defineProps<{
  modelValue: ReportDimension[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: ReportDimension[]): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

// Метаданные измерений
const DIMENSION_META: Record<ReportDimension, { icon: string; label: string }> = {
  PROJECT: { icon: 'mdi-folder-outline', label: 'reports.dimensions.project' },
  USER: { icon: 'mdi-account-outline', label: 'reports.dimensions.user' },
  DATE: { icon: 'mdi-calendar-outline', label: 'reports.dimensions.date' },
  DESCRIPTION: { icon: 'mdi-text-box-outline', label: 'reports.dimensions.description' }
}

// Доступные измерения (скрываем USER для MEMBER)
const availableDimensions = computed<ReportDimension[]>(() => {
  const all: ReportDimension[] = ['PROJECT', 'USER', 'DATE', 'DESCRIPTION']
  const canSeeOthers = workspaceStore.isCurrentPersonal || workspaceStore.canManageWorkspace
  return canSeeOthers ? all : all.filter(d => d !== 'USER')
})

// Неиспользованные измерения (для кнопки "+")
const unusedDimensions = computed(() => {
  return availableDimensions.value.filter(d => !props.modelValue.includes(d))
})

// Смена измерения по клику в dropdown
function selectDimensionForIndex(targetIndex: number, newDim: ReportDimension) {
  const currentDim = props.modelValue[targetIndex]
  if (currentDim === newDim) return

  const next = [...props.modelValue]
  const existingIndex = next.indexOf(newDim)

  if (existingIndex !== -1) {
    // Если измерение уже есть в цепочке — меняем их местами
    next[existingIndex] = currentDim
    next[targetIndex] = newDim
  } else {
    // Если новое — заменяем текущее
    next[targetIndex] = newDim
  }

  emit('update:modelValue', next)
}

function addDimension(dim: ReportDimension) {
  emit('update:modelValue', [...props.modelValue, dim])
}

function removeDimension(index: number) {
  if (props.modelValue.length <= 1) return
  const next = [...props.modelValue]
  next.splice(index, 1)
  emit('update:modelValue', next)
}
</script>

<template>
  <!-- Панель-контейнер с фоном и границами -->
  <v-card class="pipeline-panel pa-3 px-4 rounded-xl border d-flex align-center flex-wrap ga-3" elevation="0">
    <div class="d-flex align-center ga-2 text-medium-emphasis flex-shrink-0">
      <v-icon icon="mdi-layers-outline" size="18" />
      <span class="text-caption font-weight-bold text-uppercase tracking-wider">
        {{ t('reports.groupBy') }}:
      </span>
    </div>

    <div class="d-flex align-center flex-wrap ga-2">
      <template v-for="(dim, index) in modelValue" :key="dim + '-' + index">
        <!-- Стрелочка разделитель -->
        <v-icon v-if="index > 0" icon="mdi-arrow-right" size="16" class="text-medium-emphasis opacity-60 flex-shrink-0" />

        <!-- Чип измерения с выпадающим меню -->
        <v-menu location="bottom start" offset="6">
          <template #activator="{ props: menuProps }">
            <div class="dimension-chip d-flex align-center border rounded-lg overflow-hidden" v-bind="menuProps">
              <!-- Кликабельная зона для выбора другого измерения -->
              <div class="d-flex align-center ga-2 px-3 py-1 chip-content cursor-pointer">
                <v-icon :icon="DIMENSION_META[dim].icon" size="16" class="text-primary" />
                <span class="text-body-2 font-weight-medium text-h">{{ t(DIMENSION_META[dim].label) }}</span>
                <v-icon icon="mdi-chevron-down" size="14" class="text-medium-emphasis ml-1 opacity-70" />
              </div>

              <!-- Кнопка удаления (крестик) -->
              <button
                v-if="modelValue.length > 1"
                type="button"
                class="delete-btn px-2"
                :title="t('tracker.deleteEntry')"
                @click.stop="removeDimension(index)"
              >
                <v-icon icon="mdi-close" size="14" />
              </button>
            </div>
          </template>

          <!-- Выпадающий список замены / смены местами -->
          <v-list density="compact" class="bg-surface border rounded-lg py-1" min-width="160">
            <v-list-item
              v-for="available in availableDimensions"
              :key="available"
              :prepend-icon="DIMENSION_META[available].icon"
              :active="available === dim"
              color="primary"
              @click="selectDimensionForIndex(index, available)"
            >
              <v-list-item-title class="font-weight-medium">
                {{ t(DIMENSION_META[available].label) }}
              </v-list-item-title>
            </v-list-item>
          </v-list>
        </v-menu>
      </template>

      <!-- Компактная кнопка "+" добавления уровня -->
      <v-menu v-if="unusedDimensions.length > 0" location="bottom start" offset="6">
        <template #activator="{ props: addMenuProps }">
          <v-btn
            v-bind="addMenuProps"
            icon="mdi-plus"
            size="small"
            variant="tonal"
            color="primary"
            class="add-btn rounded-lg ml-1"
            :title="t('reports.addLevel')"
          />
        </template>

        <v-list density="compact" class="bg-surface border rounded-lg py-1" min-width="160">
          <v-list-item
            v-for="unused in unusedDimensions"
            :key="unused"
            :prepend-icon="DIMENSION_META[unused].icon"
            @click="addDimension(unused)"
          >
            <v-list-item-title class="font-weight-medium">
              {{ t(DIMENSION_META[unused].label) }}
            </v-list-item-title>
          </v-list-item>
        </v-list>
      </v-menu>
    </div>
  </v-card>
</template>

<style scoped>
.pipeline-panel {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
}

.bg-surface {
  background: var(--card-bg) !important;
}

.text-primary {
  color: var(--accent) !important;
}

.text-h {
  color: var(--text-h);
}

.tracking-wider {
  letter-spacing: 0.05em;
}

.dimension-chip {
  background: var(--card-bg);
  border-color: var(--border) !important;
  height: 36px;
  transition: all 0.2s ease;
}

.dimension-chip:hover {
  border-color: rgba(255, 255, 255, 0.35) !important;
}

.chip-content {
  height: 100%;
  transition: background 0.15s;
}

.chip-content:hover {
  background: rgba(255, 255, 255, 0.04);
}

.delete-btn {
  height: 100%;
  background: transparent;
  border: none;
  border-left: 1px solid var(--border);
  color: var(--text);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}

.delete-btn:hover {
  background: rgba(239, 68, 68, 0.15);
  color: #ef4444;
}

.add-btn {
  width: 36px !important;
  height: 36px !important;
}

.cursor-pointer {
  cursor: pointer;
}
</style>