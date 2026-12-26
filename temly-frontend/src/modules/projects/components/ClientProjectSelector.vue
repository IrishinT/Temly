<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { PaletteColor } from '@/common/types/colors'
import type { ProjectResponse } from '@/modules/projects/types'

const props = withDefaults(
  defineProps<{
    modelValue: number | null
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
    projectName?: string | null
    clientName?: string | null
    clientColor?: PaletteColor | null
    isArchived?: boolean
    disabled?: boolean
    projects?: ProjectResponse[]
  }>(),
  {
    density: 'compact',
    isArchived: false,
    disabled: false
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number | null): void
  (e: 'change', value: number | null): void
}>()

const { t } = useI18n()
const getEntityColor = useEntityColor()
const workspaceStore = useWorkspaceStore()
const search = ref('')
const isMenuOpen = ref(false)

const { data: loadedProjects, isLoading } = useQuery({
  queryKey: ['projects', 'active', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects?includeArchived=false')
    return res.data
  },
  enabled: computed(() => props.projects === undefined && !!workspaceStore.activeWorkspaceId)
})
const projects = computed(() => props.projects ?? loadedProjects.value)

const selectedProject = computed(() => {
  if (!props.modelValue) return null
  const found = projects.value?.find((p) => p.id === props.modelValue)
  if (found) return found

  if (props.projectName) {
    return {
      id: props.modelValue,
      name: props.projectName,
      isArchived: true,
      clientId: null,
      clientName: props.clientName || null,
      clientColor: props.clientColor || null
    }
  }

  return null
})

const isArchivedProject = computed(() => props.isArchived || !!selectedProject.value?.isArchived)

const filteredProjects = computed(() => {
  if (!projects.value) return []
  const q = search.value.toLowerCase().trim()
  if (!q) return projects.value

  return projects.value.filter((p) =>
    p.name.toLowerCase().includes(q) ||
    (p.clientName && p.clientName.toLowerCase().includes(q))
  )
})

const groupedProjects = computed(() => {
  const groups = new Map<number, {
    id: number
    name: string
    color: string
    projects: ProjectResponse[]
  }>()

  filteredProjects.value.forEach((p) => {
    if (p.clientId) {
      if (!groups.has(p.clientId)) {
        groups.set(p.clientId, {
          id: p.clientId,
          name: p.clientName || t('clients.unknownClient'),
          color: getEntityColor(p.clientColor),
          projects: []
        })
      }
      groups.get(p.clientId)!.projects.push(p)
    }
  })

  return Array.from(groups.values())
    .filter((g) => g.projects.length > 0)
    .sort((a, b) => a.name.localeCompare(b.name))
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
    :disabled="disabled"
    :close-on-content-click="false"
    location="bottom start"
    offset="4"
    min-width="auto"
  >
    <template #activator="{ props: menuProps }">
      <div
        v-bind="menuProps"
        class="client-project-selector"
        :class="[`density-${density}`, { 'is-active': isMenuOpen, 'is-disabled': disabled }]"
      >
        <v-icon
          icon="mdi-folder-outline"
          size="18"
          class="mr-2 flex-shrink-0"
          :class="isArchivedProject ? 'opacity-40' : 'text-medium-emphasis'"
        />

        <div
          class="selector-content d-flex align-center min-w-0 flex-grow-1 overflow-hidden"
          :class="{ 'archived-project-content': isArchivedProject }"
        >
          <template v-if="selectedProject">
            <span
              v-if="selectedProject.clientName"
              class="client-name font-weight-bold text-truncate flex-shrink-1"
              :style="{ color: getEntityColor(selectedProject.clientColor) }"
            >
              {{ selectedProject.clientName }}
            </span>
            <span v-if="selectedProject.clientName" class="text-medium-emphasis mx-1 opacity-50 flex-shrink-0">/</span>

            <span class="project-name text-truncate text-h font-weight-medium flex-shrink-1">
              {{ selectedProject.name }}
            </span>
          </template>
          <template v-else>
            <span class="text-medium-emphasis text-truncate">{{ placeholder || t('projects.noProject') }}</span>
          </template>
        </div>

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

    <v-card
      class="bg-surface border rounded-lg d-flex flex-column w-100"
      style="min-width: 280px;"
      max-height="380"
      elevation="6"
    >
      <div class="custom-search-wrapper border-b">
        <v-icon icon="mdi-magnify" size="18" class="text-medium-emphasis flex-shrink-0" />
        <input
          v-model="search"
          type="text"
          :placeholder="t('projects.searchPlaceholder')"
          class="custom-search-input"
          autofocus
        />
      </div>

      <div class="overflow-y-auto py-2">
        <div v-if="isLoading" class="d-flex align-center justify-center pa-4 text-medium-emphasis">
          <v-progress-circular indeterminate size="20" color="primary" class="mr-3" />
          <span class="text-caption">{{ t('common.loading') }}</span>
        </div>

        <div v-else-if="groupedProjects.length === 0" class="pa-4 text-center text-medium-emphasis text-caption">
          {{ t('projects.notFound') }}
        </div>

        <template v-else>
          <div v-for="group in groupedProjects" :key="group.id" class="project-group mb-2">
            <div
              class="group-header px-4 py-1 text-caption font-weight-bold text-uppercase"
              :style="{ color: group.color }"
            >
              {{ group.name }}
            </div>

            <div
              v-for="project in group.projects"
              :key="project.id"
              class="project-item px-4 py-2 cursor-pointer text-body-2 d-flex align-center"
              :class="{ 'is-selected': modelValue === project.id }"
              @click="selectProject(project.id)"
            >
              <span class="text-truncate text-h font-weight-medium">{{ project.name }}</span>
            </div>
          </div>
        </template>
      </div>
    </v-card>
  </v-menu>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.text-h { color: var(--ui-kit-text-primary); }
.min-w-0 { min-width: 0; }
.border-b { border-bottom: 1px solid var(--ui-kit-border); }

.client-project-selector.is-disabled { opacity: 0.5; cursor: not-allowed; }

.client-project-selector {
  display: flex;
  align-items: center;
  background-color: var(--ui-kit-surface);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  padding: 0 8px 0 12px;
  cursor: pointer;
  transition: border-color 0.2s ease;
  font-size: 0.9rem;
  width: 100%;
}
.client-project-selector:hover { border-color: rgba(255, 255, 255, 0.5); }
.client-project-selector.is-active { border-color: var(--ui-kit-primary); }

.density-compact { height: 40px; }
.density-comfortable { height: 48px; }
.density-default { height: 56px; }

.archived-project-content {
  opacity: 0.55;
}

.clear-btn { color: var(--ui-kit-text-secondary); width: 24px !important; height: 24px !important; }
.clear-btn:hover { color: var(--ui-kit-text-primary); }

.custom-search-wrapper {
  display: flex;
  align-items: center;
  padding: 10px 14px;
  background: rgba(255, 255, 255, 0.02);
}

.custom-search-input {
  background: transparent !important;
  border: none !important;
  outline: none !important;
  box-shadow: none !important;
  color: var(--ui-kit-text-primary);
  flex: 1;
  min-width: 0;
  font-size: 0.9rem;
  margin-left: 8px;
  text-overflow: ellipsis;
}

.custom-search-input:focus { outline: none !important; box-shadow: none !important; }
.custom-search-input::placeholder { color: rgba(255, 255, 255, 0.4); text-overflow: ellipsis; }

.project-item { transition: background 0.15s; padding-left: 20px !important; }
.project-item:hover { background: rgba(255, 255, 255, 0.05); }
.project-item.is-selected { background: rgba(var(--v-theme-primary), 0.15); }
.project-item.is-selected .text-h { color: var(--ui-kit-primary); }
</style>
