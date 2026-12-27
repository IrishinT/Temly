<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import InlineCreateAction from '@/common/components/InlineCreateAction.vue'
import { hexToRgba } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = withDefaults(defineProps<{
  tags: TagResponse[]
  canManage?: boolean
  limitReached?: boolean
}>(), { canManage: undefined })

const emit = defineEmits<{
  (e: 'edit-tag', tag: TagResponse): void
  (e: 'delete-tag', id: number): void
  (e: 'add-tag', name: string): void
}>()

const workspaceStore = useWorkspaceStore()
const canManage = computed(() => props.canManage ?? workspaceStore.canManageEntities)
const { t } = useI18n()
const getEntityColor = useEntityColor()
const creatingTag = ref(false)
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <EmptyState v-if="tags.length === 0" icon="mdi-tag-outline" :title="t('tags.empty')" />

    <InlineCreateAction
      v-if="canManage"
      key="tag-create"
      :editing="creatingTag"
      :placeholder="t('tags.newTagPlaceholder')"
      :add-label="t('tags.addBtn')"
      :save-label="t('common.save')"
      :cancel-label="t('common.cancel')"
      :max-length="50"
      :disabled="limitReached"
      appearance="accent"
      @start="creatingTag = true"
      @save="emit('add-tag', $event); creatingTag = false"
      @cancel="creatingTag = false"
    />

    <TransitionGroup name="entity-row" class="entity-list d-flex flex-column ga-2 mt-2" tag="div">
      <div v-for="tag in tags" :key="tag.id" class="tag-item d-flex align-center justify-space-between px-4 py-3 rounded-lg border">
        <div
          class="tag-badge entity-tag text-truncate"
          :style="{
            color: getEntityColor(tag.color),
            backgroundColor: hexToRgba(getEntityColor(tag.color), 0.15)
          }"
        >
          {{ tag.name }}
        </div>

        <div v-if="canManage" class="entity-actions d-flex align-center">
          <v-tooltip :text="t('common.edit')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-pencil-outline" class="entity-action entity-action-edit" :aria-label="t('common.edit')" @click="emit('edit-tag', tag)" /></template></v-tooltip>
          <v-tooltip :text="t('common.delete')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-trash-can-outline" class="entity-action entity-action-delete" :aria-label="t('common.delete')" @click="emit('delete-tag', tag.id)" /></template></v-tooltip>
        </div>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--surface) !important; }
.text-h { color: var(--text-primary); }
.tag-item { background: var(--surface); border-color: var(--border) !important; transition: background 0.15s; }
.tag-item:hover { background: var(--surface-hover-overlay); }

.tag-badge {
  border-radius: 6px;
  padding: 4px 10px;
  font-size: var(--type-metadata-size);
  font-weight: 700;
  max-width: 100%;
}
.entity-list { position: relative; --field-fill: var(--field-fill-light); }
.entity-list > * { max-height: 72px; overflow: hidden; }
.entity-row-enter-active, .entity-row-leave-active { overflow: hidden; transition: opacity var(--motion-standard) ease, transform var(--motion-standard) ease, max-height var(--motion-standard) ease; }
.entity-row-move { transition: transform var(--motion-standard) ease; }
.entity-row-enter-from, .entity-row-leave-to { max-height: 0 !important; opacity: 0; transform: translateY(4px); }
.entity-row-leave-active { position: absolute; inset-inline: 0; }
.entity-tag { border-radius: 4px; font-family: var(--v-font-body); font-size: 0.74rem; }
</style>
