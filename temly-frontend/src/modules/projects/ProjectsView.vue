<script setup lang="ts">
import { ref, computed } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { getPaletteColorHex } from '@/common/utils/colors'
import ClientDialog from '@/modules/clients/components/ClientDialog.vue'

import type { ClientResponse, CreateClientRequest } from '@/modules/clients/types'
import type { ProjectResponse, CreateProjectRequest } from '@/modules/projects/types'
import DeleteProjectDialog from './components/DeleteProjectDialog.vue'

const queryClient = useQueryClient()

// Вкладки: 'active' или 'archived'
const currentTab = ref<'active' | 'archived'>('active')
const searchQuery = ref('')

const isClientDialogOpen = ref(false)
const editingClient = ref<ClientResponse | null>(null)
const newProjectNames = ref<Record<string, string>>({})

// 1. Загрузка клиентов (всегда запрашиваем полный список с архивом при переходе на вкладку архив)
const { data: rawClients, isLoading: isClientsLoading } = useQuery({
  queryKey: computed(() => ['clients', currentTab.value]),
  queryFn: async () => {
    const includeArchived = currentTab.value === 'archived'
    const res = await api.get<ClientResponse[]>('/clients', {
      params: { includeArchived }
    })
    return res.data
  },
  staleTime: 0
})

// 2. Загрузка проектов (эндпоинт 9.2, отдающий все проекты при includeArchived=true)
const { data: allProjects, isLoading: isProjectsLoading } = useQuery({
  queryKey: computed(() => ['projects', currentTab.value]),
  queryFn: async () => {
    const includeArchived = currentTab.value === 'archived'
    const res = await api.get<ProjectResponse[]>('/projects', {
      params: { includeArchived }
    })
    return res.data
  },
  staleTime: 0
})

const isLoading = computed(() => isClientsLoading.value || isProjectsLoading.value)

// 3. Объединяем клиентов и их проекты
const clients = computed(() => {
  if (!rawClients.value) return []
  return rawClients.value.map(client => {
    const clientProjects = (allProjects.value || []).filter(
      p => Number(p.clientId) === Number(client.id)
    )
    return {
      ...client,
      projects: clientProjects
    }
  })
})

// Активные клиенты (показываются на вкладке «Активные»)
const activeClients = computed(() => {
  return clients.value
    .filter(c => !c.isArchived)
    .map(c => ({
      ...c,
      projects: c.projects.filter(p => !p.isArchived)
    }))
})

// Архивные элементы (для вкладки «Архив»)
const archivedProjects = computed(() => {
  return (allProjects.value || []).filter(p => p.isArchived)
})

const archivedClients = computed(() => {
  return clients.value.filter(c => c.isArchived)
})

const totalArchivedCount = computed(() => {
  return archivedProjects.value.length + archivedClients.value.length
})

// Поиск по активным клиентам
const filteredActiveClients = computed(() => {
  const q = searchQuery.value.toLowerCase().trim()
  if (!q) return activeClients.value

  return activeClients.value.filter(c =>
    c.name.toLowerCase().includes(q) ||
    c.projects.some(p => p.name.toLowerCase().includes(q))
  )
})

// Мутации
const saveClientMutation = useMutation({
  mutationFn: async (payload: CreateClientRequest) => {
    if (editingClient.value) {
      return api.put(`/clients/${editingClient.value.id}`, payload)
    }
    return api.post('/clients', payload)
  },
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['clients'] })
    queryClient.invalidateQueries({ queryKey: ['projects'] })
    isClientDialogOpen.value = false
    editingClient.value = null
  }
})

const toggleArchiveClientMutation = useMutation({
  mutationFn: (id: number) => api.patch(`/clients/${id}/archive`),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['clients'] })
    queryClient.invalidateQueries({ queryKey: ['projects'] })
  }
})

const createProjectMutation = useMutation({
  mutationFn: (payload: CreateProjectRequest) => api.post('/projects', payload),
  onSuccess: (_, vars) => {
    newProjectNames.value[String(vars.clientId)] = ''
    queryClient.invalidateQueries({ queryKey: ['clients'] })
    queryClient.invalidateQueries({ queryKey: ['projects'] })
  }
})

const toggleArchiveProjectMutation = useMutation({
  mutationFn: (id: number) => api.patch(`/projects/${id}/archive`),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['clients'] })
    queryClient.invalidateQueries({ queryKey: ['projects'] })
  }
})

const deleteProjectMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/projects/${id}`),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['clients'] })
    queryClient.invalidateQueries({ queryKey: ['projects'] })
  }
})

function openCreateClient() {
  editingClient.value = null
  isClientDialogOpen.value = true
}

function openEditClient(client: ClientResponse) {
  editingClient.value = client
  isClientDialogOpen.value = true
}

function handleAddProject(clientId: number) {
  const name = (newProjectNames.value[String(clientId)] || '').trim()
  if (!name) return

  createProjectMutation.mutate({ name, clientId })
}

const projectToDelete = ref<ProjectResponse | null>(null)
const isDeleteDialogOpen = ref(false)

function openDeleteProjectDialog(project: ProjectResponse) {
  projectToDelete.value = project
  isDeleteDialogOpen.value = true
}

function handleConfirmDelete() {
  if (!projectToDelete.value) return
  deleteProjectMutation.mutate(projectToDelete.value.id, {
    onSuccess: () => {
      isDeleteDialogOpen.value = false
      projectToDelete.value = null
    }
  })
}

</script>

<template>
  <div class="clients-projects-view">
    <!-- Шапка страницы -->
    <header class="d-flex align-center justify-space-between flex-wrap ga-4 mb-4">
      <div>
        <h2 class="text-h5 font-weight-bold mb-1">Клиенты и проекты</h2>
        <p class="text-caption text-medium-emphasis mb-0">
          Управляйте клиентами и связанными с ними проектами
        </p>
      </div>

      <v-btn
        color="primary"
        variant="flat"
        prepend-icon="mdi-plus"
        class="text-none font-weight-bold px-4 rounded-lg"
        @click="openCreateClient"
      >
        Новый клиент
      </v-btn>
    </header>

    <!-- Вкладки «Активные» и «Архив» -->
    <div class="d-flex align-center justify-space-between flex-wrap border-b mb-5 ga-3">
      <v-tabs v-model="currentTab" color="primary" density="comfortable">
        <v-tab value="active" class="text-none font-weight-bold">
          <v-icon icon="mdi-folder-outline" size="18" class="mr-2" />
          Активные
        </v-tab>
        <v-tab value="archived" class="text-none font-weight-bold">
          <v-icon icon="mdi-archive-outline" size="18" class="mr-2" />
          Архив
          <v-chip
            v-if="totalArchivedCount > 0"
            size="x-small"
            color="warning"
            variant="flat"
            class="ml-2 font-weight-bold"
          >
            {{ totalArchivedCount }}
          </v-chip>
        </v-tab>
      </v-tabs>

      <!-- Поиск (на вкладке активных) -->
      <div v-if="currentTab === 'active'" style="width: 260px;" class="pb-2">
        <v-text-field
          v-model="searchQuery"
          placeholder="Поиск..."
          density="compact"
          variant="outlined"
          hide-details
          prepend-inner-icon="mdi-magnify"
          clearable
        />
      </div>
    </div>

    <!-- Загрузка -->
    <div v-if="isLoading" class="d-flex align-center justify-center pa-12 text-medium-emphasis">
      <v-progress-circular indeterminate size="28" color="primary" class="mr-3" />
      <span>Загрузка данных...</span>
    </div>

    <template v-else>
      <!-- ВКЛАДКА 1: АКТИВНЫЕ КЛИЕНТЫ И ПРОЕКТЫ -->
      <div v-if="currentTab === 'active'" class="d-flex flex-column ga-5">
        <div v-if="filteredActiveClients.length === 0" class="text-center py-12 text-medium-emphasis border rounded-xl bg-surface">
          <v-icon icon="mdi-folder-outline" size="48" class="mb-2 opacity-50" />
          <div class="text-body-1 font-weight-medium">Активных клиентов пока нет</div>
          <div class="text-caption">Создайте клиента, чтобы начать вести учет проектов</div>
        </div>

        <v-card
          v-for="client in filteredActiveClients"
          :key="client.id"
          class="client-card pa-4 rounded-xl border bg-surface"
          elevation="0"
        >
          <!-- Шапка клиента -->
          <div class="d-flex align-center justify-space-between flex-wrap ga-2 pb-3 border-b mb-3">
            <div class="d-flex align-center ga-3 min-w-0">
              <span
                class="client-color-badge"
                :style="{ backgroundColor: getPaletteColorHex(client.color) }"
              ></span>
              <div>
                <span class="text-subtitle-1 font-weight-bold text-h" :style="{ color: getPaletteColorHex(client.color) }">
                  {{ client.name }}
                </span>
                <div v-if="client.notes" class="text-caption text-medium-emphasis text-truncate" style="max-width: 450px;">
                  {{ client.notes }}
                </div>
              </div>
            </div>

            <!-- Действия с клиентом -->
            <div class="d-flex align-center ga-1">
              <v-btn icon="mdi-pencil-outline" size="small" variant="text" color="medium-emphasis" title="Редактировать" @click="openEditClient(client)" />
              <v-btn
                icon="mdi-archive-arrow-down-outline"
                size="small"
                variant="text"
                color="medium-emphasis"
                title="Отправить клиента в архив"
                @click="toggleArchiveClientMutation.mutate(client.id)"
              />
            </div>
          </div>

          <!-- Список проектов -->
          <div class="projects-list d-flex flex-column ga-2 mb-3">
            <div
              v-for="project in client.projects"
              :key="project.id"
              class="project-item d-flex align-center justify-space-between px-3 py-2 rounded-lg border"
            >
              <div class="d-flex align-center ga-2 min-w-0">
                <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis" />
                <span class="text-body-2 font-weight-medium text-h text-truncate">{{ project.name }}</span>
              </div>

              <div class="d-flex align-center ga-1">
                <v-btn
                  icon="mdi-archive-arrow-down-outline"
                  size="small"
                  variant="text"
                  color="medium-emphasis"
                  title="Отправить проект в архив"
                  @click="toggleArchiveProjectMutation.mutate(project.id)"
                />
              </div>
            </div>

            <div v-if="client.projects.length === 0" class="text-caption text-medium-emphasis py-2 px-1">
              У клиента пока нет проектов
            </div>
          </div>

          <!-- Форма добавления проекта -->
          <form class="d-flex ga-2 align-center pt-2" @submit.prevent="handleAddProject(client.id)">
            <input
              v-model="newProjectNames[String(client.id)]"
              type="text"
              placeholder="Название нового проекта..."
              class="project-quick-input flex-grow-1"
            />
            <v-btn
              type="submit"
              color="primary"
              variant="tonal"
              size="small"
              class="text-none font-weight-bold px-3 rounded-lg"
              :disabled="!newProjectNames[String(client.id)]?.trim()"
            >
              Добавить
            </v-btn>
          </form>
        </v-card>
      </div>

      <!-- ВКЛАДКА 2: АРХИВ (ПРОЕКТЫ И КЛИЕНТЫ) -->
      <div v-else-if="currentTab === 'archived'" class="d-flex flex-column ga-6">
        <div v-if="totalArchivedCount === 0" class="text-center py-12 text-medium-emphasis border rounded-xl bg-surface">
          <v-icon icon="mdi-archive-outline" size="48" class="mb-2 opacity-50" />
          <div class="text-body-1 font-weight-medium">В архиве пусто</div>
          <div class="text-caption">Здесь будут отображаться заархивированные клиенты и проекты</div>
        </div>

        <!-- 1. Заархивированные проекты -->
        <div v-if="archivedProjects.length > 0">
          <h3 class="text-subtitle-1 font-weight-bold mb-3 d-flex align-center ga-2">
            <v-icon icon="mdi-folder-zip-outline" color="warning" size="20" />
            <span>Заархивированные проекты</span>
            <v-chip size="x-small" color="warning" variant="tonal" class="font-weight-bold">{{ archivedProjects.length }}</v-chip>
          </h3>

          <div class="d-flex flex-column ga-2">
            <div
              v-for="project in archivedProjects"
              :key="project.id"
              class="project-item d-flex align-center justify-space-between px-4 py-3 rounded-xl border bg-surface"
            >
              <div class="d-flex align-center ga-3 min-w-0">
                <span
                  class="client-color-badge"
                  :style="{ backgroundColor: getPaletteColorHex(project.clientColor) }"
                ></span>
                <div class="min-w-0">
                  <div class="text-body-2 font-weight-bold text-h text-truncate">{{ project.name }}</div>
                  <div class="text-caption text-medium-emphasis text-truncate" :style="{ color: getPaletteColorHex(project.clientColor) }">
                    Клиент: {{ project.clientName || '—' }}
                  </div>
                </div>
              </div>

              <!-- Кнопка восстановления -->
              <div class="d-flex align-center ga-2">
                <v-btn
                  color="primary"
                  variant="tonal"
                  size="small"
                  prepend-icon="mdi-package-up"
                  class="text-none font-weight-bold rounded-lg"
                  title="Вернуть проект в работу"
                  @click="toggleArchiveProjectMutation.mutate(project.id)"
                >
                  Восстановить
                </v-btn>

                <!-- Вызывает диалог с кнопкой удержания -->
                <v-btn
                  icon="mdi-trash-can-outline"
                  size="small"
                  variant="text"
                  color="error"
                  title="Удалить проект навсегда"
                  @click="openDeleteProjectDialog(project)"
                />
              </div>
            </div>
          </div>
        </div>

        <!-- 2. Заархивированные клиенты -->
        <div v-if="archivedClients.length > 0">
          <h3 class="text-subtitle-1 font-weight-bold mb-3 d-flex align-center ga-2">
            <v-icon icon="mdi-domain-off" color="warning" size="20" />
            <span>Заархивированные клиенты</span>
            <v-chip size="x-small" color="warning" variant="tonal" class="font-weight-bold">{{ archivedClients.length }}</v-chip>
          </h3>

          <div class="d-flex flex-column ga-2">
            <div
              v-for="client in archivedClients"
              :key="client.id"
              class="project-item d-flex align-center justify-space-between px-4 py-3 rounded-xl border bg-surface"
            >
              <div class="d-flex align-center ga-3 min-w-0">
                <span
                  class="client-color-badge"
                  :style="{ backgroundColor: getPaletteColorHex(client.color) }"
                ></span>
                <div>
                  <div class="text-body-2 font-weight-bold text-h" :style="{ color: getPaletteColorHex(client.color) }">
                    {{ client.name }}
                  </div>
                  <div v-if="client.notes" class="text-caption text-medium-emphasis">{{ client.notes }}</div>
                </div>
              </div>

              <v-btn
                color="primary"
                variant="tonal"
                size="small"
                prepend-icon="mdi-package-up"
                class="text-none font-weight-bold rounded-lg"
                @click="toggleArchiveClientMutation.mutate(client.id)"
              >
                Восстановить
              </v-btn>
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- Диалог создания/редактирования клиента -->
    <ClientDialog
      v-model="isClientDialogOpen"
      :client="editingClient"
      :loading="saveClientMutation.isPending.value"
      @save="saveClientMutation.mutate($event)"
    />

    <DeleteProjectDialog
      v-model="isDeleteDialogOpen"
      :project-name="projectToDelete?.name"
      :loading="deleteProjectMutation.isPending.value"
      @confirm="handleConfirmDelete"
    />
  </div>
</template>

<style scoped>
.clients-projects-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.min-w-0 { min-width: 0; }
.border-b { border-bottom: 1px solid var(--border); }

.client-card {
  border-color: var(--border) !important;
  transition: border-color 0.2s;
}

.client-color-badge {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  display: inline-block;
  flex-shrink: 0;
}

.project-item {
  background: var(--card-bg);
  border-color: rgba(255, 255, 255, 0.05) !important;
  transition: background 0.15s;
}

.project-item:hover {
  background: rgba(255, 255, 255, 0.03);
}

.project-quick-input {
  padding: 0.45rem 0.75rem;
  border-radius: 6px;
  border: 1px solid var(--border);
  background: var(--card-bg);
  color: var(--text-h);
  font-size: 0.85rem;
  outline: none;
  transition: border-color 0.2s;
}

.project-quick-input:focus {
  border-color: var(--accent);
}
</style>