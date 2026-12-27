<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import InlineCreateAction from '@/common/components/InlineCreateAction.vue'
import { useEntityColor } from '@/common/composables/useEntityColor'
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
const getEntityColor = useEntityColor()
const creatingProjectFor = ref<number | null>(null)

function startInlineProjectCreation(clientId: number) {
  creatingProjectFor.value = clientId
}

function cancelInlineProjectCreation() {
  creatingProjectFor.value = null
}

function saveInlineProject(clientId: number, name: string) {
  if (!name || props.projectsLimitReached) return
  emit('add-project', clientId, name)
  cancelInlineProjectCreation()
}
</script>

<template>
  <div class="d-flex flex-column ga-5">
    <EmptyState v-if="clients.length === 0" icon="mdi-folder-outline" :title="t('clients.noClients')" :subtitle="t('clients.noClientsSub')" />

    <v-card v-for="client in clients" :key="client.id" class="pa-4 rounded-xl border bg-surface" elevation="0">
      <div class="d-flex align-center justify-space-between flex-wrap ga-2 pb-3 border-b mb-3">
        <div class="d-flex align-center ga-3 min-w-0">
          <span class="color-badge" :style="{ backgroundColor: getEntityColor(client.color) }"></span>
          <div>
            <span class="text-subtitle-1 font-weight-bold text-h" :style="{ color: getEntityColor(client.color) }">
              {{ client.name }}
            </span>
            <div v-if="client.notes" class="text-caption text-medium-emphasis text-truncate" style="max-width: 450px;">
              {{ client.notes }}
            </div>
          </div>
        </div>
        <div v-if="canManage" class="entity-actions d-flex align-center">
          <v-tooltip :text="t('common.edit')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-pencil-outline" class="entity-action entity-action-edit" :aria-label="t('common.edit')" @click="emit('edit-client', client)" /></template></v-tooltip>
          <v-tooltip :text="t('common.archiveAction')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-archive-arrow-down-outline" class="entity-action entity-action-archive" :aria-label="t('common.archiveAction')" @click="emit('archive-client', client.id)" /></template></v-tooltip>
        </div>
      </div>

      <TransitionGroup name="entity-row" class="entity-list d-flex flex-column ga-2 mb-3" tag="div">
        <div v-for="project in client.projects" :key="project.id" class="project-item d-flex align-center justify-space-between px-3 py-2 rounded-lg border">
          <div class="d-flex align-center ga-2 min-w-0">
            <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis" />
            <span class="text-body-2 font-weight-medium text-h text-truncate">{{ project.name }}</span>
          </div>
          <div v-if="canManage" class="entity-actions d-flex align-center">
            <v-tooltip :text="t('common.edit')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-pencil-outline" class="entity-action entity-action-edit" :aria-label="t('common.edit')" @click="emit('edit-project', project)" /></template></v-tooltip>
            <v-tooltip :text="t('common.archiveAction')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-archive-arrow-down-outline" class="entity-action entity-action-archive" :aria-label="t('common.archiveAction')" @click="emit('archive-project', project.id)" /></template></v-tooltip>
          </div>
        </div>
        <div v-if="client.projects.length === 0 && creatingProjectFor !== client.id" key="no-projects" class="text-caption text-medium-emphasis py-2 px-1">
          {{ t('clients.noProjects') }}
        </div>
        <InlineCreateAction
          v-if="canManage"
          :key="`project-create-${client.id}`"
          :editing="creatingProjectFor === client.id"
          :placeholder="t('projects.active.newProjectPlaceholder')"
          :add-label="t('projects.active.addProject')"
          :save-label="t('common.save')"
          :cancel-label="t('common.cancel')"
          :max-length="100"
          :disabled="projectsLimitReached"
          @start="startInlineProjectCreation(client.id)"
          @save="saveInlineProject(client.id, $event)"
          @cancel="cancelInlineProjectCreation"
        />
      </TransitionGroup>
    </v-card>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--surface) !important; }
.text-h { color: var(--text-primary); }
.min-w-0 { min-width: 0; }
.border-b { border-bottom: 1px solid var(--border); }
.color-badge { width: 14px; height: 14px; border-radius: 50%; display: inline-block; flex-shrink: 0; }
.project-item { background: var(--surface); border-color: var(--border) !important; transition: background 0.15s; }
.project-item:hover { background: var(--surface-hover-overlay); }
.entity-list { position: relative; --field-fill: var(--field-fill-light); }
.entity-list > * { max-height: 72px; overflow: hidden; }
.entity-row-enter-active, .entity-row-leave-active { overflow: hidden; transition: opacity var(--motion-standard) ease, transform var(--motion-standard) ease, max-height var(--motion-standard) ease; }
.entity-row-move { transition: transform var(--motion-standard) ease; }
.entity-row-enter-from, .entity-row-leave-to { max-height: 0 !important; opacity: 0; transform: translateY(4px); }
.entity-row-leave-active { position: absolute; inset-inline: 0; }
</style>
