<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { pickColorForName } from '@/common/utils/colors'
import { useNotificationStore } from '@/common/stores/notification'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useWorkspaceSettings } from '@/modules/workspace/composables/useWorkspaceSettings'
import { useWorkspaceUsage, isUsageFull } from '@/modules/limits/composables/useWorkspaceUsage'
import UsageChips from '@/modules/limits/components/UsageChips.vue'

import ActiveTab from './components/ActiveTab.vue'
import TagsTab from './components/TagsTab.vue'
import ArchiveTab from './components/ArchiveTab.vue'

import ClientDialog from '@/modules/projects/components/ClientDialog.vue'
import ProjectDialog from './components/ProjectDialog.vue'
import DeleteProjectDialog from './components/DeleteProjectDialog.vue'
import TagDialog from '@/modules/tags/components/TagDialog.vue'
import type { ProjectResponse, CreateProjectRequest,
  UpdateProjectRequest, ClientResponse, CreateClientRequest } from '@/modules/projects/types'
import type { TagResponse, CreateTagRequest } from '@/modules/tags/types'

const { t } = useI18n()
const queryClient = useQueryClient()
const notify = useNotificationStore()
const workspaceStore = useWorkspaceStore()

// Запрет удаления проектов из настроек пространства: кнопка неактивна, диалог не открывается
const { data: workspaceSettings } = useWorkspaceSettings()
const preventProjectDelete = computed(() => workspaceSettings.value?.preventProjectDelete ?? false)
const preventClientDelete = computed(() => workspaceSettings.value?.preventClientDelete ?? false)

const { data: usage } = useWorkspaceUsage()
const isClientsLimitReached = computed(() => isUsageFull(usage.value?.clients))
const isProjectsLimitReached = computed(() => isUsageFull(usage.value?.projects))
const isTagsLimitReached = computed(() => isUsageFull(usage.value?.tags))
const usageItems = computed(() => [
  { label: t('settings.limitsClients'), item: usage.value?.clients },
  { label: t('settings.limitsProjects'), item: usage.value?.projects },
  { label: t('settings.limitsTags'), item: usage.value?.tags }
])

// Проверка прав доступа к странице (Owner, Admin, Manager)
const canAccess = computed(() => workspaceStore.canManageEntities)

const currentTab = ref<'active' | 'archived' | 'tags'>('active')
const searchQuery = ref('')

const isClientDialogOpen = ref(false)
const editingClient = ref<ClientResponse | null>(null)
const clientError = ref('')

const isProjectDialogOpen = ref(false)
const editingProject = ref<ProjectResponse | null>(null)
const projectError = ref('')

const isDeleteDialogOpen = ref(false)
const projectToDelete = ref<ProjectResponse | null>(null)

const isDeleteClientDialogOpen = ref(false)
const clientToDelete = ref<ClientResponse | null>(null)

const isTagDialogOpen = ref(false)
const editingTag = ref<TagResponse | null>(null)
const tagError = ref('')

const { data: rawClients, isLoading: isClientsLoading } = useQuery({
  queryKey: computed(() => ['clients', currentTab.value === 'archived']),
  queryFn: async () => (await api.get<ClientResponse[]>('/clients', { params: { includeArchived: currentTab.value === 'archived' } })).data,
  enabled: computed(() => workspaceStore.canManageEntities),
  staleTime: 0
})

const { data: allProjects, isLoading: isProjectsLoading } = useQuery({
  queryKey: computed(() => ['projects', currentTab.value === 'archived']),
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects', { params: { includeArchived: currentTab.value === 'archived' } })).data,
  enabled: computed(() => workspaceStore.canManageEntities),
  staleTime: 0
})

const { data: tags, isLoading: isTagsLoading } = useQuery({
  queryKey: ['tags'],
  queryFn: async () => (await api.get<TagResponse[]>('/tags')).data,
  enabled: computed(() => workspaceStore.canManageEntities)
})

const isLoading = computed(() => isClientsLoading.value || isProjectsLoading.value || isTagsLoading.value)

const clients = computed(() => {
  if (!rawClients.value) return []
  return rawClients.value.map(client => ({
    ...client,
    projects: (allProjects.value || []).filter(p => Number(p.clientId) === Number(client.id))
  }))
})

const archivedProjects = computed(() => (allProjects.value || []).filter(p => p.isArchived))
const archivedClients = computed(() => clients.value.filter(c => c.isArchived))
const totalArchivedCount = computed(() => archivedProjects.value.length + archivedClients.value.length)

const filteredActiveClients = computed(() => {
  const active = clients.value.filter(c => !c.isArchived).map(c => ({ ...c, projects: c.projects.filter(p => !p.isArchived) }))
  const q = searchQuery.value.toLowerCase().trim()
  if (!q) return active
  return active.filter(c => c.name.toLowerCase().includes(q) || c.projects.some(p => p.name.toLowerCase().includes(q)))
})

const updateQueries = () => {
  queryClient.invalidateQueries({ queryKey: ['clients'] })
  queryClient.invalidateQueries({ queryKey: ['projects'] })
  queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
}

const saveClientMutation = useMutation({
  mutationFn: (payload: CreateClientRequest) =>
    editingClient.value ? api.put(`/clients/${editingClient.value.id}`, payload) : api.post('/clients', payload),
  onSuccess: () => {
    updateQueries()
    isClientDialogOpen.value = false
    clientError.value = ''
  },
  onError: (err: unknown) => {
    clientError.value = getApiErrorMessage(err) || t('common.errors.server')
  }
})

const toggleArchiveClientMutation = useMutation({
  mutationFn: (id: number) => api.patch(`/clients/${id}/archive`),
  onSuccess: updateQueries,
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})

const createProjectMutation = useMutation({
  mutationFn: (payload: CreateProjectRequest) => api.post('/projects', payload),
  onSuccess: updateQueries,
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})

const updateProjectMutation = useMutation({
  mutationFn: (payload: UpdateProjectRequest) => api.put(`/projects/${editingProject.value!.id}`, payload),
  onSuccess: () => {
    updateQueries()
    isProjectDialogOpen.value = false
    projectError.value = ''
  },
  onError: (err: unknown) => {
    projectError.value = getApiErrorMessage(err) || t('common.errors.server')
  }
})

const toggleArchiveProjectMutation = useMutation({
  mutationFn: (id: number) => api.patch(`/projects/${id}/archive`),
  onSuccess: updateQueries,
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})

const deleteProjectMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/projects/${id}`),
  onSuccess: () => {
    updateQueries()
    isDeleteDialogOpen.value = false
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})

const deleteClientMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/clients/${id}/delete`),
  onSuccess: () => {
    updateQueries()
    isDeleteClientDialogOpen.value = false
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})

const saveTagMutation = useMutation({
  mutationFn: (payload: CreateTagRequest) =>
    editingTag.value ? api.put(`/tags/${editingTag.value.id}`, payload) : api.post('/tags', payload),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['tags'] })
    queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
    isTagDialogOpen.value = false
    tagError.value = ''
  },
  onError: (err: unknown) => {
    const msg = getApiErrorMessage(err) || t('common.errors.server')
    refreshAfterApiError(queryClient, err)
    if (isTagDialogOpen.value) {
      tagError.value = msg
    } else {
      notify.error(msg)
    }
  }
})

const deleteTagMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/tags/${id}`),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['tags'] })
    queryClient.invalidateQueries({ queryKey: ['workspace-usage'] })
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})

function handleAddProject(clientId: number, name: string) { createProjectMutation.mutate({ name, clientId }) }
function handleAddTag(name: string) { saveTagMutation.mutate({ name, color: pickColorForName(name) }) }
function openDeleteProjectDialog(project: ProjectResponse) { if (preventProjectDelete.value) return; projectToDelete.value = project; isDeleteDialogOpen.value = true }
function handleConfirmDelete() { if (projectToDelete.value) deleteProjectMutation.mutate(projectToDelete.value.id) }
function openDeleteClientDialog(client: ClientResponse) { if (preventClientDelete.value) return; clientToDelete.value = client; isDeleteClientDialogOpen.value = true }
function handleConfirmDeleteClient() { if (clientToDelete.value) deleteClientMutation.mutate(clientToDelete.value.id) }
</script>

<template>
  <div class="clients-projects-view">
    <!-- Защитная заглушка при отсутствии прав -->
    <v-card v-if="!canAccess" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
      <v-icon icon="mdi-shield-lock-outline" size="56" color="error" class="mb-3 opacity-60" />
      <h3 class="text-h6 font-weight-bold mb-2">{{ t('live.accessDeniedTitle') }}</h3>
      <p class="text-body-2 text-medium-emphasis mb-0" style="max-width: 480px; margin: 0 auto;">
        {{ t('common.errors.accessDenied') }}
      </p>
    </v-card>

    <template v-else>
      <header class="d-flex align-center justify-space-between flex-wrap ga-4 mb-4">
        <div>
          <h2 class="text-h5 font-weight-bold mb-1">{{ t('projects.title') }}</h2>
          <p class="text-caption text-medium-emphasis mb-0">{{ t('projects.subtitle') }}</p>
        </div>

        <v-btn
          v-if="currentTab === 'active'"
          color="primary"
          variant="flat"
          prepend-icon="mdi-plus"
          class="text-none font-weight-bold px-4 rounded-lg"
          :disabled="isClientsLimitReached"
          :title="isClientsLimitReached ? t('common.limitReached') : undefined"
          @click="editingClient = null; clientError = ''; isClientDialogOpen = true"
        >
          {{ t('clients.newClient') }}
        </v-btn>
      </header>

      <UsageChips :items="usageItems" class="mb-4" />

      <div class="d-flex align-center justify-space-between flex-wrap border-b mb-5 ga-3">
        <v-tabs v-model="currentTab" color="primary" density="comfortable">
          <v-tab value="active" class="text-none font-weight-bold">
            <v-icon icon="mdi-folder-outline" size="18" class="mr-2" />
            {{ t('projects.tabs.active') }}
          </v-tab>
          <v-tab value="tags" class="text-none font-weight-bold">
            <v-icon icon="mdi-tag-outline" size="18" class="mr-2" />
            {{ t('projects.tabs.tags') }}
          </v-tab>
          <v-tab value="archived" class="text-none font-weight-bold">
            <v-icon icon="mdi-archive-outline" size="18" class="mr-2" />
            {{ t('projects.tabs.archive') }}
            <span v-if="totalArchivedCount > 0" class="archive-count ml-2">{{ totalArchivedCount }}</span>
          </v-tab>
        </v-tabs>

        <div v-if="currentTab === 'active'" style="width: 260px;" class="pb-2">
          <v-text-field
            v-model="searchQuery"
            :placeholder="t('common.searching')"
            density="compact"
            variant="outlined"
            hide-details
            prepend-inner-icon="mdi-magnify"
            clearable
          />
        </div>
      </div>

      <div v-if="isLoading" class="d-flex align-center justify-center pa-12 text-medium-emphasis">
        <v-progress-circular indeterminate size="28" color="primary" class="mr-3" />
        <span>{{ t('common.loading') }}</span>
      </div>

      <template v-else>
        <ActiveTab
          v-if="currentTab === 'active'"
          :clients="filteredActiveClients"
          :projects-limit-reached="isProjectsLimitReached"
          @edit-client="(c) => { editingClient = c; clientError = ''; isClientDialogOpen = true }"
          @archive-client="toggleArchiveClientMutation.mutate"
          @edit-project="(p) => { editingProject = p; projectError = ''; isProjectDialogOpen = true }"
          @archive-project="toggleArchiveProjectMutation.mutate"
          @add-project="handleAddProject"
        />

        <TagsTab
          v-else-if="currentTab === 'tags'"
          :tags="tags || []"
          :limit-reached="isTagsLimitReached"
          @add-tag="handleAddTag"
          @edit-tag="(t) => { editingTag = t; tagError = ''; isTagDialogOpen = true }"
          @delete-tag="deleteTagMutation.mutate"
        />

        <ArchiveTab
          v-else-if="currentTab === 'archived'"
          :archived-projects="archivedProjects"
          :archived-clients="archivedClients"
          @restore-project="toggleArchiveProjectMutation.mutate"
          @delete-project="openDeleteProjectDialog"
          :prevent-project-delete="preventProjectDelete"
          @restore-client="toggleArchiveClientMutation.mutate"
          @delete-client="openDeleteClientDialog"
          :prevent-client-delete="preventClientDelete"
        />
      </template>

      <ClientDialog
        v-model="isClientDialogOpen"
        :client="editingClient"
        :loading="saveClientMutation.isPending.value"
        :error="clientError"
        @save="saveClientMutation.mutate"
        @clear-error="clientError = ''"
      />

      <ProjectDialog
        v-model="isProjectDialogOpen"
        :project="editingProject"
        :loading="updateProjectMutation.isPending.value"
        :error="projectError"
        @save="updateProjectMutation.mutate"
        @clear-error="projectError = ''"
      />

      <TagDialog
        v-model="isTagDialogOpen"
        :tag="editingTag"
        :loading="saveTagMutation.isPending.value"
        :error="tagError"
        @save="saveTagMutation.mutate"
        @clear-error="tagError = ''"
      />

      <DeleteProjectDialog
        v-model="isDeleteDialogOpen"
        :item-name="projectToDelete?.name"
        :loading="deleteProjectMutation.isPending.value"
        @confirm="handleConfirmDelete"
      />

      <DeleteProjectDialog
        v-model="isDeleteClientDialogOpen"
        i18n-prefix="projects.deleteClientDialog"
        :item-name="clientToDelete?.name"
        :loading="deleteClientMutation.isPending.value"
        @confirm="handleConfirmDeleteClient"
      />
    </template>
  </div>
</template>

<style scoped>
.clients-projects-view { display: flex; flex-direction: column; flex: 1; }
.bg-surface { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; }
.border-b { border-bottom: 1px solid var(--ui-kit-border); }
.archive-count { background: rgba(255, 255, 255, 0.1); color: var(--ui-kit-text-primary); font-size: 0.75rem; padding: 2px 6px; border-radius: 12px; }
</style>
