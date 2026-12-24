<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { getPaletteColorHex } from '@/common/utils/colors'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = withDefaults(defineProps<{
  clients: ClientResponse[]
  canManage?: boolean
  projectsLimitReached?: boolean
}>(), { canManage: undefined })

const emit = defineEmits<{
  (e: 'edit-client', client: ClientResponse): void
  (e: 'archive-client', id: number): void
  (e: 'edit-project', project: ProjectResponse): void
  (e: 'archive-project', id: number): void
  (e: 'add-project', clientId: number, name: string): void
}>()

const workspaceStore = useWorkspaceStore()
const canManage = computed(() => props.canManage ?? workspaceStore.canManageEntities)
const { t } = useI18n()
const newProjectNames = ref<Record<string, string>>({})

function handleAddProject(clientId: number) {
  const name = (newProjectNames.value[String(clientId)] || '').trim()
  if (name) {
    emit('add-project', clientId, name)
    newProjectNames.value[String(clientId)] = ''
  }
}
</script>

<template>
  <div class="d-flex flex-column ga-5">
    <div v-if="clients.length === 0" class="text-center py-12 text-medium-emphasis border rounded-xl bg-surface">
      <v-icon icon="mdi-folder-outline" size="48" class="mb-2 opacity-50" />
      <div class="text-body-1 font-weight-medium">{{ t('clients.noClients') }}</div>
      <div class="text-caption">{{ t('clients.noClientsSub') }}</div>
    </div>

    <v-card v-for="client in clients" :key="client.id" class="pa-4 rounded-xl border bg-surface" elevation="0">
      <div class="d-flex align-center justify-space-between flex-wrap ga-2 pb-3 border-b mb-3">
        <div class="d-flex align-center ga-3 min-w-0">
          <span class="color-badge" :style="{ backgroundColor: getPaletteColorHex(client.color) }"></span>
          <div>
            <span class="text-subtitle-1 font-weight-bold text-h" :style="{ color: getPaletteColorHex(client.color) }">
              {{ client.name }}
            </span>
            <div v-if="client.notes" class="text-caption text-medium-emphasis text-truncate" style="max-width: 450px;">
              {{ client.notes }}
            </div>
          </div>
        </div>
        <div v-if="canManage" class="d-flex align-center ga-1">
          <v-btn icon="mdi-pencil-outline" size="small" variant="text" color="medium-emphasis" @click="emit('edit-client', client)" />
          <v-btn icon="mdi-archive-arrow-down-outline" size="small" variant="text" color="medium-emphasis" @click="emit('archive-client', client.id)" />
        </div>
      </div>

      <div class="d-flex flex-column ga-2 mb-3">
        <div v-for="project in client.projects" :key="project.id" class="project-item d-flex align-center justify-space-between px-3 py-2 rounded-lg border">
          <div class="d-flex align-center ga-2 min-w-0">
            <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis" />
            <span class="text-body-2 font-weight-medium text-h text-truncate">{{ project.name }}</span>
          </div>
          <div v-if="canManage" class="d-flex align-center ga-1">
            <v-btn icon="mdi-pencil-outline" size="small" variant="text" color="medium-emphasis" @click="emit('edit-project', project)" />
            <v-btn icon="mdi-archive-arrow-down-outline" size="small" variant="text" color="medium-emphasis" @click="emit('archive-project', project.id)" />
          </div>
        </div>
        <div v-if="client.projects.length === 0" class="text-caption text-medium-emphasis py-2 px-1">
          {{ t('clients.noProjects') }}
        </div>
      </div>

      <form v-if="canManage" class="d-flex ga-2 align-center pt-2" @submit.prevent="handleAddProject(client.id)">
        <input
          v-model="newProjectNames[String(client.id)]"
          type="text"
          :placeholder="t('projects.active.newProjectPlaceholder')"
          class="quick-input flex-grow-1"
          :disabled="projectsLimitReached"
        />
        <v-btn
          type="submit"
          color="primary"
          variant="flat"
          height="38"
          class="text-none font-weight-bold px-4 rounded-lg"
          :disabled="projectsLimitReached || !newProjectNames[String(client.id)]?.trim()"
          :title="projectsLimitReached ? t('common.limitReached') : undefined"
        >
          {{ t('projects.active.addProject') }}
        </v-btn>
      </form>
    </v-card>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.min-w-0 { min-width: 0; }
.border-b { border-bottom: 1px solid var(--border); }
.color-badge { width: 14px; height: 14px; border-radius: 50%; display: inline-block; flex-shrink: 0; }
.project-item { background: var(--card-bg); border-color: rgba(255, 255, 255, 0.05) !important; transition: background 0.15s; }
.project-item:hover { background: rgba(255, 255, 255, 0.03); }
.quick-input { height: 38px; padding: 0 0.85rem; border-radius: 6px; border: 1px solid var(--border); background: var(--card-bg); color: var(--text-h); font-size: 0.9rem; outline: none; transition: border-color 0.2s; }
.quick-input:focus { border-color: var(--accent); }
</style>
