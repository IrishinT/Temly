<script setup lang="ts">
import { ref, computed } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { getPaletteColorHex, pickColorForName, hexToRgba } from '@/common/utils/colors'
import type { TagResponse, CreateTagRequest } from '@/modules/tags/types'

const props = withDefaults(
  defineProps<{
    modelValue: number[]
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
    allowCreate?: boolean
    hideSearch?: boolean
  }>(),
  {
    modelValue: () => [],
    density: 'compact',
    allowCreate: true,
    hideSearch: false
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number[]): void
}>()

const queryClient = useQueryClient()
const search = ref('')
const isMenuOpen = ref(false)

const { data: tags, isLoading } = useQuery({
  queryKey: ['tags'],
  queryFn: async () => {
    const res = await api.get<TagResponse[]>('/tags')
    return res.data
  }
})

const selectedTags = computed(() => {
  if (!tags.value) return []
  return tags.value.filter(t => props.modelValue.includes(t.id))
})

// Показываем максимум 2 тега в шапке, остальные считаем
const visibleTags = computed(() => selectedTags.value.slice(0, 2))
const hiddenTagsCount = computed(() => Math.max(0, selectedTags.value.length - 2))

const searchQuery = computed(() => search.value.trim())

const filteredTags = computed(() => {
  if (!tags.value) return []
  const q = searchQuery.value.toLowerCase()
  if (!q) return tags.value
  return tags.value.filter(t => t.name.toLowerCase().includes(q))
})

const hasExactMatch = computed(() => {
  if (!tags.value || !searchQuery.value) return true
  return tags.value.some(t => t.name.toLowerCase() === searchQuery.value.toLowerCase())
})

const createMutation = useMutation({
  mutationFn: async (name: string) => {
    const payload: CreateTagRequest = { name, color: pickColorForName(name) }
    const res = await api.post<TagResponse>('/tags', payload)
    return res.data
  },
  onSuccess: (newTag) => {
    queryClient.invalidateQueries({ queryKey: ['tags'] })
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
  if (!props.allowCreate) return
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
    min-width="240"
  >
    <!-- Шапка селектора -->
    <template #activator="{ props: menuProps }">
      <div
        v-bind="menuProps"
        class="tag-selector"
        :class="[`density-${density}`, { 'is-active': isMenuOpen }]"
      >
        <v-icon icon="mdi-tag-outline" size="18" class="text-medium-emphasis mr-2 flex-shrink-0" />

        <!-- Контейнер скрывает всё, что выходит за пределы, запрещает перенос строк (flex-nowrap) -->
         <div class="selector-content d-flex align-center flex-nowrap ga-1 flex-grow-1 min-w-0 overflow-hidden">
          <template v-if="selectedTags.length > 0">
            <!-- Чистый бейдж без крестика -->
            <div
              v-for="tag in visibleTags"
              :key="tag.id"
              class="tag-badge d-flex align-center min-w-0 flex-shrink-1"
              :style="{ 
                color: getPaletteColorHex(tag.color), 
                backgroundColor: hexToRgba(getPaletteColorHex(tag.color), 0.15) 
              }"
            >
              <span class="text-caption font-weight-bold text-truncate">{{ tag.name }}</span>
            </div>
            
            <!-- Бейдж +N -->
            <div v-if="hiddenTagsCount > 0" class="tag-badge text-caption font-weight-bold flex-shrink-0" style="background: rgba(255,255,255,0.1)">
              +{{ hiddenTagsCount }}
            </div>
          </template>
          <template v-else>
            <span class="text-medium-emphasis text-truncate">{{ placeholder || 'Теги' }}</span>
          </template>
        </div>

        <v-icon icon="mdi-chevron-down" size="18" class="text-medium-emphasis ml-2 flex-shrink-0" />
      </div>
    </template>

    <!-- Выпадающее меню -->
    <v-card class="bg-surface border rounded-lg d-flex flex-column" max-height="380" elevation="6">
      <div v-if="!hideSearch" class="custom-search-wrapper border-b">
        <v-icon icon="mdi-magnify" size="18" class="text-medium-emphasis flex-shrink-0" />
        <input v-model="search" type="text" :placeholder="allowCreate ? 'Найти или создать...' : 'Поиск тегов...'" class="custom-search-input" autofocus @keydown.enter.prevent="handleCreate" />
      </div>

      <div class="overflow-y-auto py-2">
        <div v-if="isLoading" class="d-flex align-center justify-center pa-4 text-medium-emphasis">
          <v-progress-circular indeterminate size="20" color="primary" class="mr-3" />
          <span class="text-caption">Загрузка...</span>
        </div>
        
        <template v-else>
          <div v-if="allowCreate && searchQuery && !hasExactMatch" class="tag-item create-item px-4 py-2 cursor-pointer text-body-2 d-flex align-center min-w-0" @click="handleCreate">
            <v-icon icon="mdi-plus" size="18" color="primary" class="mr-3 flex-shrink-0" />
            <span class="text-truncate">Создать <b>"{{ searchQuery }}"</b></span>
          </div>

          <div v-if="filteredTags.length === 0 && !searchQuery" class="pa-4 text-center text-medium-emphasis text-caption">Теги не найдены</div>

          <div v-for="tag in filteredTags" :key="tag.id" class="tag-item px-4 py-2 cursor-pointer d-flex align-center min-w-0" @click="toggleTag(tag.id)">
            <v-checkbox-btn :model-value="modelValue.includes(tag.id)" density="compact" color="primary" class="mr-3 flex-shrink-0 pointer-events-none" />
            
            <div 
              class="tag-badge-list text-truncate"
              :style="{ color: getPaletteColorHex(tag.color), backgroundColor: hexToRgba(getPaletteColorHex(tag.color), 0.15) }"
            >
              {{ tag.name }}
            </div>
          </div>
        </template>
      </div>
    </v-card>
  </v-menu>
</template>

<style scoped>
.bg-surface { background: var(--card-bg) !important; }
.text-h { color: var(--text-h); }
.min-w-0 { min-width: 0; }
.border-b { border-bottom: 1px solid var(--border); }
.overflow-hidden { overflow: hidden; }

.tag-selector {
  display: flex; align-items: center;
  background-color: var(--card-bg); border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px; padding: 4px 8px 4px 12px; cursor: pointer;
  transition: border-color 0.2s ease; font-size: 0.9rem; width: 100%;
}
.tag-selector:hover { border-color: rgba(255, 255, 255, 0.5); }
.tag-selector.is-active { border-color: var(--accent); }

.density-compact { min-height: 40px; }
.density-comfortable { min-height: 48px; }
.density-default { min-height: 56px; }

/* Настоящие бейджи (в шапке) с жестким ограничением ширины */
.tag-badge {
  border-radius: 6px;
  padding: 2px 8px; /* Увеличили отступ для читаемости */
  height: 24px;
  max-width: 120px;
}

.tag-remove-btn { cursor: pointer; opacity: 0.6; transition: opacity 0.2s; }
.tag-remove-btn:hover { opacity: 1; }

.tag-badge-list {
  border-radius: 6px;
  padding: 2px 8px;
  font-size: 0.8rem;
  font-weight: 700;
  max-width: 140px; /* Ограничиваем длинные теги в списке */
  display: inline-block;
}

.custom-search-wrapper { display: flex; align-items: center; padding: 10px 14px; background: rgba(255, 255, 255, 0.02); }
.custom-search-input { background: transparent !important; border: none !important; outline: none !important; box-shadow: none !important; color: var(--text-h); flex: 1; min-width: 0; font-size: 0.9rem; margin-left: 8px; text-overflow: ellipsis; }
.custom-search-input::placeholder { color: rgba(255, 255, 255, 0.4); text-overflow: ellipsis; }

.tag-item { transition: background 0.15s; }
.tag-item:hover { background: rgba(255, 255, 255, 0.05); }
.create-item { background: rgba(var(--v-theme-primary), 0.1); color: var(--accent); }
.create-item:hover { background: rgba(var(--v-theme-primary), 0.18); }
.pointer-events-none { pointer-events: none; }
</style>