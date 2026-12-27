<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = withDefaults(defineProps<{
  archivedProjects: ProjectResponse[]
  canManage?: boolean
  archivedClients: ClientResponse[]
  preventProjectDelete?: boolean
  preventClientDelete?: boolean
}>(), { canManage: undefined })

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
    <EmptyState v-if="archivedProjects.length === 0 && archivedClients.length === 0" icon="mdi-archive-outline" :title="t('projects.archive.empty')" />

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

          <div v-if="canManage" class="entity-actions d-flex align-center">
            <v-tooltip :text="t('common.restoreFromArchive')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-archive-arrow-up-outline" class="entity-action-restore" :aria-label="t('common.restoreFromArchive')" @click="emit('restore-project', project.id)" /></template></v-tooltip>
            <v-tooltip :text="preventProjectDelete ? t('settings.projectDeleteBlocked') : t('common.delete')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-trash-can-outline" class="entity-action-delete" :aria-label="t('common.delete')" :disabled="preventProjectDelete" @click="emit('delete-project', project)" /></template></v-tooltip>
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
          <div v-if="canManage" class="entity-actions d-flex align-center">
            <v-tooltip :text="t('common.restoreFromArchive')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-archive-arrow-up-outline" class="entity-action-restore" :aria-label="t('common.restoreFromArchive')" @click="emit('restore-client', client.id)" /></template></v-tooltip>
            <v-tooltip :text="preventClientDelete ? t('settings.clientDeleteBlocked') : t('common.delete')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-trash-can-outline" class="entity-action-delete" :aria-label="t('common.delete')" :disabled="preventClientDelete" @click="emit('delete-client', client)" /></template></v-tooltip>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--surface) !important; }
.text-h { color: var(--text-primary); }
.min-w-0 { min-width: 0; }
.color-badge { width: 14px; height: 14px; border-radius: 50%; display: inline-block; flex-shrink: 0; }
.archive-item { border-color: var(--border) !important; }
.opacity-60 { opacity: 0.6; }
</style>
