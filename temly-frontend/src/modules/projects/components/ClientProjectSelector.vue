<script setup lang="ts">
import BaseButton from '@/common/components/BaseButton.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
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

const { data: loadedProjects, isLoading, isError, refetch } = useQuery({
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
    content-class="entity-selector-menu"
  >
    <template #activator="{ props: menuProps }">
      <div
        v-bind="menuProps"
        class="entity-selector client-project-selector"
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

        <v-tooltip v-if="selectedProject" :text="t('common.clear')">
          <template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-close" size="24" variant="text" class="clear-btn ml-1 flex-shrink-0" :aria-label="t('common.clear')" @click.stop="selectProject(null)" /></template>
        </v-tooltip>
        <v-icon v-else icon="mdi-chevron-down" size="18" class="text-medium-emphasis ml-2 flex-shrink-0" />
      </div>
    </template>

    <v-card
      class="border rounded-lg d-flex flex-column w-100"
      min-width="280"
      max-height="380"
      elevation="6"
    >
      <div class="custom-search-wrapper">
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
        <LoadingIndicator v-if="isLoading" :size="20" class="pa-4 text-medium-emphasis">{{ t('common.loading') }}</LoadingIndicator>
        <div v-else-if="isError && !projects" class="pa-4 text-center">
          <p>{{ t('common.errors.server') }}</p>
          <BaseButton kind="outlined" size="small" class="mt-2" @click="refetch()">{{ t('common.retry') }}</BaseButton>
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
              class="project-item px-4 cursor-pointer text-body-2 d-flex align-center"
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
.text-h { color: var(--text-primary); }
.min-w-0 { min-width: 0; }

.client-project-selector.is-disabled { opacity: 0.5; cursor: not-allowed; }

.density-compact { height: 40px; }
.density-comfortable { height: 48px; }
.density-default { height: 56px; }

.archived-project-content {
  opacity: 0.55;
}

.clear-btn { color: var(--text-secondary); width: 24px; height: 24px; }
.clear-btn:hover { color: var(--text-primary); }

.project-item.is-selected .text-h { color: var(--primary); }
</style>
