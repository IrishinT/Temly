<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = withDefaults(defineProps<{
  archivedProjects: ProjectResponse[]
  canManage?: boolean
  archivedClients: ClientResponse[]
  preventProjectDelete?: boolean
  preventClientDelete?: boolean
  uiKitDemo?: boolean
}>(), { canManage: undefined, uiKitDemo: false })

const emit = defineEmits<{
  (e: 'restore-project', id: number): void
  (e: 'delete-project', project: ProjectResponse): void
  (e: 'restore-client', id: number): void
  (e: 'delete-client', client: ClientResponse): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const getEntityColor = useEntityColor()
const canManage = computed(() => props.canManage ?? workspaceStore.canManageEntities)
</script>

<template>
  <div class="d-flex flex-column ga-6">
    <div v-if="archivedProjects.length === 0 && archivedClients.length === 0" class="text-center py-12 text-medium-emphasis border rounded-xl bg-surface">
      <v-icon icon="mdi-archive-outline" size="48" class="mb-2 opacity-50" />
      <div class="text-body-1 font-weight-medium">{{ t('projects.archive.empty') }}</div>
    </div>

    <!-- ПРОЕКТЫ -->
    <div v-if="archivedProjects.length > 0">
      <h3 class="text-subtitle-1 font-weight-bold text-medium-emphasis mb-3 d-flex align-center ga-2">
        <v-icon icon="mdi-folder-zip-outline" size="20" />
        <span>{{ t('projects.archive.projectsTitle') }}</span>
      </h3>
      <div class="d-flex flex-column ga-2">
        <div v-for="project in archivedProjects" :key="project.id" class="archive-item d-flex align-center justify-space-between px-4 py-3 rounded-xl border bg-surface">
          <div class="d-flex align-center ga-2 min-w-0 opacity-60">
            <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis" />
            <span v-if="project.clientName" class="font-weight-bold text-truncate" style="max-width: 150px;">{{ project.clientName }}</span>
            <span v-if="project.clientName" class="text-medium-emphasis mx-1">/</span>
            <span class="text-body-2 font-weight-medium text-truncate">{{ project.name }}</span>
          </div>

          <div v-if="canManage" :class="['d-flex align-center ga-2', uiKitDemo && 'ui-kit-entity-actions']">
            <v-btn v-if="uiKitDemo" icon="mdi-archive-arrow-up-outline" size="small" variant="text" class="ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-restore" :aria-label="t('common.restoreFromArchive')" :title="t('common.restoreFromArchive')" @click="emit('restore-project', project.id)" />
            <v-btn v-else color="primary" variant="flat" size="small" prepend-icon="mdi-package-up" class="text-none font-weight-bold rounded-lg px-4" @click="emit('restore-project', project.id)">
              {{ t('projects.archive.restoreBtn') }}
            </v-btn>
            <v-btn icon="mdi-trash-can-outline" size="small" variant="text" :color="uiKitDemo ? undefined : 'error'" :class="uiKitDemo && 'ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-delete'" :aria-label="uiKitDemo ? t('common.delete') : undefined" :disabled="preventProjectDelete" :title="preventProjectDelete ? t('settings.projectDeleteBlocked') : (uiKitDemo ? t('common.delete') : undefined)" @click="emit('delete-project', project)" />
          </div>
        </div>
      </div>
    </div>

    <!-- КЛИЕНТЫ -->
    <div v-if="archivedClients.length > 0">
      <h3 class="text-subtitle-1 font-weight-bold text-medium-emphasis mb-3 d-flex align-center ga-2 mt-4">
        <v-icon icon="mdi-domain-off" size="20" />
        <span>{{ t('projects.archive.clientsTitle') }}</span>
      </h3>
      <div class="d-flex flex-column ga-2">
        <div v-for="client in archivedClients" :key="client.id" class="archive-item d-flex align-center justify-space-between px-4 py-3 rounded-xl border bg-surface">
          <div class="d-flex align-center ga-3 min-w-0 opacity-60">
            <span class="color-badge" :style="{ backgroundColor: getEntityColor(client.color) }"></span>
            <div class="text-body-2 font-weight-bold text-h">{{ client.name }}</div>
          </div>
          <div v-if="canManage" :class="['d-flex align-center ga-2', uiKitDemo && 'ui-kit-entity-actions']">
            <v-btn v-if="uiKitDemo" icon="mdi-archive-arrow-up-outline" size="small" variant="text" class="ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-restore" :aria-label="t('common.restoreFromArchive')" :title="t('common.restoreFromArchive')" @click="emit('restore-client', client.id)" />
            <v-btn v-else color="primary" variant="flat" size="small" prepend-icon="mdi-package-up" class="text-none font-weight-bold rounded-lg px-4" @click="emit('restore-client', client.id)">
              {{ t('projects.archive.restoreBtn') }}
            </v-btn>
            <v-btn icon="mdi-trash-can-outline" size="small" variant="text" :color="uiKitDemo ? undefined : 'error'" :class="uiKitDemo && 'ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-delete'" :aria-label="uiKitDemo ? t('common.delete') : undefined" :disabled="preventClientDelete" :title="preventClientDelete ? t('settings.clientDeleteBlocked') : (uiKitDemo ? t('common.delete') : undefined)" @click="emit('delete-client', client)" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.text-h { color: var(--ui-kit-text-primary); }
.min-w-0 { min-width: 0; }
.color-badge { width: 14px; height: 14px; border-radius: 50%; display: inline-block; flex-shrink: 0; }
.archive-item { border-color: rgba(255, 255, 255, 0.05) !important; }
.opacity-60 { opacity: 0.6; }
</style>
