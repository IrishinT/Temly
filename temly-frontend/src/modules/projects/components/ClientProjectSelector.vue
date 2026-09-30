<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { getPaletteColorHex, NO_ENTITY_COLOR } from '@/common/utils/colors'
import type { ProjectResponse } from '@/modules/projects/types'

const props = withDefaults(
  defineProps<{
    modelValue: number | null
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
  }>(),
  {
    density: 'compact'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number | null): void
  (e: 'change', value: number | null): void
}>()

const { t } = useI18n()
const search = ref('')
const isMenuOpen = ref(false)

// Загружаем только активные проекты неархивных клиентов
const { data: projects, isLoading } = useQuery({
  queryKey: ['projects', 'active'],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects?includeArchived=false')
    return res.data
  }
})

// Находим текущий выбранный проект для отображения в "шапке"
const selectedProject = computed(() => {
  if (!projects.value || !props.modelValue) return null
  return projects.value.find((p) => p.id === props.modelValue) || null
})

// Поиск по имени проекта и имени клиента
const filteredProjects = computed(() => {
  if (!projects.value) return []
  const q = search.value.toLowerCase().trim()
  if (!q) return projects.value
  
  return projects.value.filter((p) =>
    p.name.toLowerCase().includes(q) ||
    (p.clientName && p.clientName.toLowerCase().includes(q))
  )
})

// Группировка проектов по Клиентам
const groupedProjects = computed(() => {
  const groups = new Map<number | 'internal', {
    id: number | 'internal'
    name: string
    color: string
    projects: ProjectResponse[]
  }>()

  // Инициализируем группу для внутренних проектов
  groups.set('internal', {
    id: 'internal',
    name: 'Внутренние проекты', // (Или t('projects.internal') если добавите в локали)
    color: NO_ENTITY_COLOR,
    projects: []
  })

  filteredProjects.value.forEach((p) => {
    if (!p.clientId) {
      groups.get('internal')!.projects.push(p)
    } else {
      if (!groups.has(p.clientId)) {
        groups.set(p.clientId, {
          id: p.clientId,
          name: p.clientName || 'Неизвестный клиент',
          color: getPaletteColorHex(p.clientColor),
          projects: []
        })
      }
      groups.get(p.clientId)!.projects.push(p)
    }
  })

  // Возвращаем только непустые группы
  const res = Array.from(groups.values()).filter((g) => g.projects.length > 0)
  
  // Сортировка: Сначала по алфавиту клиентов, внутренние проекты - всегда в конце
  return res.sort((a, b) => {
    if (a.id === 'internal') return 1
    if (b.id === 'internal') return -1
    return a.name.localeCompare(b.name)
  })
})

function selectProject(id: number | null) {
  emit('update:modelValue', id)
  emit('change', id)
  isMenuOpen.value = false
  search.value = ''
}
</script>

<template>
  <v-menu
    v-model="isMenuOpen"
    :close-on-content-click="false"
    location="bottom start"
    offset="4"
    max-width="320"
    min-width="260"
  >
    <!-- Шапка (Кнопка селектора) -->
    <template #activator="{ props: menuProps }">
      <div
        v-bind="menuProps"
        class="client-project-selector"
        :class="[`density-${density}`, { 'is-active': isMenuOpen }]"
      >
        <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis mr-2 flex-shrink-0" />

        <div class="selector-content d-flex align-center min-w-0 flex-grow-1">
          <template v-if="selectedProject">
            <span
              class="project-dot mr-2 flex-shrink-0"
              :style="{ backgroundColor: getPaletteColorHex(selectedProject.clientColor) }"
            ></span>
            <span
              v-if="selectedProject.clientName"
              class="client-name mr-1 text-truncate font-weight-medium flex-shrink-0"
              style="max-width: 100px;"
              :style="{ color: getPaletteColorHex(selectedProject.clientColor) }"
            >
              {{ selectedProject.clientName }}
            </span>
            <span v-if="selectedProject.clientName" class="text-medium-emphasis mr-1 opacity-50 flex-shrink-0">/</span>
            <span class="project-name text-truncate text-h">{{ selectedProject.name }}</span>
          </template>
          <template v-else>
            <span class="text-medium-emphasis text-truncate">{{ placeholder || t('projects.noProject') }}</span>
          </template>
        </div>

        <!-- Кнопка очистки -->
        <v-btn
          v-if="selectedProject"
          icon="mdi-close"
          size="18"
          variant="text"
          class="clear-btn ml-1 flex-shrink-0"
          @click.stop="selectProject(null)"
        />
        <v-icon v-else icon="mdi-chevron-down" size="18" class="text-medium-emphasis ml-2 flex-shrink-0" />
      </div>
    </template>

    <!-- Выпадающее меню с поиском -->
    <v-card class="bg-surface border rounded-lg d-flex flex-column" max-height="380" elevation="6">
      <div class="pa-2 border-b">
        <v-text-field
          v-model="search"
          placeholder="Поиск по клиенту или проекту..."
          density="compact"
          variant="outlined"
          hide-details
          prepend-inner-icon="mdi-magnify"
          autofocus
          clearable
          class="search-input"
        />
      </div>

      <div class="overflow-y-auto py-2">
        <div v-if="isLoading" class="d-flex align-center justify-center pa-4 text-medium-emphasis">
          <v-progress-circular indeterminate size="20" color="primary" class="mr-3" />
          <span class="text-caption">Загрузка...</span>
        </div>
        
        <div v-else-if="groupedProjects.length === 0" class="pa-4 text-center text-medium-emphasis text-caption">
          Проекты не найдены
        </div>
        
        <template v-else>
          <div v-for="group in groupedProjects" :key="group.id" class="project-group mb-2">
            <!-- Заголовок Клиента -->
            <div 
              class="group-header px-4 py-1 text-caption font-weight-bold text-uppercase d-flex align-center ga-2" 
              :style="{ color: group.color }"
            >
              {{ group.name }}
            </div>
            
            <!-- Список проектов клиента -->
            <div
              v-for="project in group.projects"
              :key="project.id"
              class="project-item px-4 py-2 cursor-pointer text-body-2 d-flex align-center"
              :class="{ 'is-selected': modelValue === project.id }"
              @click="selectProject(project.id)"
            >
              <span
                class="project-dot mr-3 flex-shrink-0"
                :style="{ backgroundColor: group.color }"
              ></span>
              <span class="text-truncate text-h">{{ project.name }}</span>
            </div>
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

/* Стили кнопки-активатора, имитирующие стандартный v-text-field outlined */
.client-project-selector {
  display: flex;
  align-items: center;
  background-color: var(--card-bg);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  padding: 0 8px 0 12px;
  cursor: pointer;
  transition: border-color 0.2s ease;
  font-size: 0.9rem;
  width: 100%;
}

.client-project-selector:hover {
  border-color: rgba(255, 255, 255, 0.5);
}

.client-project-selector.is-active {
  border-color: var(--accent);
}

.density-compact { height: 40px; }
.density-comfortable { height: 48px; }
.density-default { height: 56px; }

.min-w-0 { min-width: 0; }

.project-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.clear-btn {
  color: var(--text);
  width: 24px !important;
  height: 24px !important;
}

.clear-btn:hover {
  color: var(--text-h);
}

/* Стили выпадающего списка */
.search-input :deep(.v-field) {
  background: var(--bg) !important;
  border-radius: 6px;
  font-size: 0.85rem;
}

.project-item {
  transition: background 0.15s;
}

.project-item:hover {
  background: rgba(255, 255, 255, 0.05);
}

.project-item.is-selected {
  background: rgba(var(--v-theme-primary), 0.15);
}

.project-item.is-selected .text-h {
  font-weight: 600;
  color: var(--accent);
}

.border-b {
  border-bottom: 1px solid var(--border);
}
</style>