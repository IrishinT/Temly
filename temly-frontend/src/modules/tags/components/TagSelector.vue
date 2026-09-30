<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { getPaletteColorHex, PALETTE_MAP } from '@/common/utils/colors'
import type { PaletteColor } from '@/common/types/colors'
import type { TagResponse, CreateTagRequest } from '@/modules/tags/types'

const props = withDefaults(
  defineProps<{
    modelValue: number[]
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
  }>(),
  {
    modelValue: () => [],
    density: 'compact'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number[]): void
}>()

const { t } = useI18n()
const queryClient = useQueryClient()

const search = ref('')
const isMenuOpen = ref(false)

// 1. Загрузка существующих тегов
const { data: tags, isLoading } = useQuery({
  queryKey: ['tags'],
  queryFn: async () => {
    const res = await api.get<TagResponse[]>('/tags')
    return res.data
  }
})

// 2. Вычисляем выбранные теги для отображения в "шапке" (чипы)
const selectedTags = computed(() => {
  if (!tags.value) return []
  return tags.value.filter(t => props.modelValue.includes(t.id))
})

// 3. Поиск и создание
const searchQuery = computed(() => search.value.trim())

const filteredTags = computed(() => {
  if (!tags.value) return []
  const q = searchQuery.value.toLowerCase()
  if (!q) return tags.value
  return tags.value.filter(t => t.name.toLowerCase().includes(q))
})

// Проверяем, есть ли уже точное совпадение
const hasExactMatch = computed(() => {
  if (!tags.value || !searchQuery.value) return true
  return tags.value.some(t => t.name.toLowerCase() === searchQuery.value.toLowerCase())
})

// Простой генератор детерминированного цвета на основе строки
function pickColorForName(name: string): PaletteColor {
  const keys = Object.keys(PALETTE_MAP) as PaletteColor[]
  const hash = name.split('').reduce((acc, char) => acc + char.charCodeAt(0), 0)
  return keys[hash % keys.length]
}

// 4. Мутация создания тега на лету
const createMutation = useMutation({
  mutationFn: async (name: string) => {
    const payload: CreateTagRequest = { 
      name, 
      color: pickColorForName(name) 
    }
    const res = await api.post<TagResponse>('/tags', payload)
    return res.data
  },
  onSuccess: (newTag) => {
    queryClient.invalidateQueries({ queryKey: ['tags'] })
    // Автоматически выбираем свежесозданный тег
    emit('update:modelValue', [...props.modelValue, newTag.id])
    search.value = ''
  }
})

function toggleTag(id: number) {
  if (props.modelValue.includes(id)) {
    emit('update:modelValue', props.modelValue.filter(val => val !== id))
  } else {
    emit('update:modelValue', [...props.modelValue, id])
  }
}

function removeTag(id: number) {
  emit('update:modelValue', props.modelValue.filter(val => val !== id))
}

function handleCreate() {
  if (!searchQuery.value || hasExactMatch.value || createMutation.isPending.value) return
  createMutation.mutate(searchQuery.value)
}
</script>

<template>
  <v-menu
    v-model="isMenuOpen"
    :close-on-content-click="false"
    location="bottom start"
    offset="4"
    max-width="280"
    min-width="220"
  >
    <!-- Шапка селектора -->
    <template #activator="{ props: menuProps }">
      <div
        v-bind="menuProps"
        class="tag-selector"
        :class="[`density-${density}`, { 'is-active': isMenuOpen }]"
      >
        <v-icon icon="mdi-tag-outline" size="18" class="text-medium-emphasis mr-2 flex-shrink-0" />

        <div class="selector-content d-flex align-center flex-wrap ga-1 flex-grow-1 min-w-0">
          <template v-if="selectedTags.length > 0">
            <div
              v-for="tag in selectedTags"
              :key="tag.id"
              class="tag-chip d-flex align-center"
              :style="{ color: getPaletteColorHex(tag.color), borderColor: getPaletteColorHex(tag.color) }"
            >
              <span class="text-caption font-weight-bold mx-2">{{ tag.name }}</span>
              <v-icon
                icon="mdi-close"
                size="12"
                class="tag-remove-btn"
                @click.stop="removeTag(tag.id)"
              />
            </div>
          </template>
          <template v-else>
            <span class="text-medium-emphasis text-truncate">{{ placeholder || 'Теги' }}</span>
          </template>
        </div>

        <v-icon icon="mdi-chevron-down" size="18" class="text-medium-emphasis ml-2 flex-shrink-0" />
      </div>
    </template>

    <!-- Выпадающее меню с поиском -->
    <v-card class="bg-surface border rounded-lg d-flex flex-column" max-height="380" elevation="6">
      <div class="pa-2 border-b">
        <v-text-field
          v-model="search"
          placeholder="Найти или создать..."
          density="compact"
          variant="outlined"
          hide-details
          prepend-inner-icon="mdi-magnify"
          autofocus
          clearable
          class="search-input"
          @keydown.enter.prevent="handleCreate"
        />
      </div>

      <div class="overflow-y-auto py-2">
        <div v-if="isLoading" class="d-flex align-center justify-center pa-4 text-medium-emphasis">
          <v-progress-circular indeterminate size="20" color="primary" class="mr-3" />
          <span class="text-caption">Загрузка...</span>
        </div>
        
        <template v-else>
          <!-- Кнопка создания тега (появляется только если нет точного совпадения) -->
          <div
            v-if="searchQuery && !hasExactMatch"
            class="tag-item create-item px-4 py-2 cursor-pointer text-body-2 d-flex align-center"
            @click="handleCreate"
          >
            <v-icon icon="mdi-plus" size="18" color="primary" class="mr-3 flex-shrink-0" />
            <span class="text-truncate">
              Создать <b>"{{ searchQuery }}"</b>
            </span>
          </div>

          <div v-if="filteredTags.length === 0 && !searchQuery" class="pa-4 text-center text-medium-emphasis text-caption">
            Теги не найдены
          </div>

          <!-- Список найденных тегов -->
          <div
            v-for="tag in filteredTags"
            :key="tag.id"
            class="tag-item px-4 py-2 cursor-pointer text-body-2 d-flex align-center"
            @click="toggleTag(tag.id)"
          >
            <v-checkbox-btn
              :model-value="modelValue.includes(tag.id)"
              density="compact"
              color="primary"
              class="mr-3 flex-shrink-0 pointer-events-none"
            />
            <span class="tag-dot mr-2 flex-shrink-0" :style="{ backgroundColor: getPaletteColorHex(tag.color) }"></span>
            <span class="text-truncate text-h">{{ tag.name }}</span>
          </div>
        </template>
      </div>
    </v-card>
  </v-menu>
</template>

<style scoped>
.bg-surface {
  background: var(--card-bg) !important;
}

.text-h {
  color: var(--text-h);
}

/* Стили кнопки-активатора */
.tag-selector {
  display: flex;
  align-items: center;
  background-color: var(--card-bg);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  padding: 4px 8px 4px 12px;
  cursor: pointer;
  transition: border-color 0.2s ease;
  font-size: 0.9rem;
  width: 100%;
}

.tag-selector:hover {
  border-color: rgba(255, 255, 255, 0.5);
}

.tag-selector.is-active {
  border-color: var(--accent);
}

.density-compact { min-height: 40px; }
.density-comfortable { min-height: 48px; }
.density-default { min-height: 56px; }

.min-w-0 { min-width: 0; }

/* Цветные бейджики внутри шапки */
.tag-chip {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid;
  border-radius: 12px;
  padding: 1px 4px 1px 0;
  height: 24px;
}

.tag-remove-btn {
  cursor: pointer;
  opacity: 0.6;
  transition: opacity 0.2s;
  padding-right: 4px;
}

.tag-remove-btn:hover {
  opacity: 1;
}

.tag-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

/* Стили выпадающего списка */
.search-input :deep(.v-field) {
  background: var(--bg) !important;
  border-radius: 6px;
  font-size: 0.85rem;
}

.tag-item {
  transition: background 0.15s;
}

.tag-item:hover {
  background: rgba(255, 255, 255, 0.05);
}

.create-item {
  background: rgba(var(--v-theme-primary), 0.1);
  color: var(--accent);
}

.create-item:hover {
  background: rgba(var(--v-theme-primary), 0.18);
}

.pointer-events-none {
  pointer-events: none;
}

.border-b {
  border-bottom: 1px solid var(--border);
}
</style>