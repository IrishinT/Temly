<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import InlineCreateAction from '@/common/components/InlineCreateAction.vue'
import { hexToRgba } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = withDefaults(defineProps<{
  tags: TagResponse[]
  canManage?: boolean
  limitReached?: boolean
  uiKitDemo?: boolean
  inlineTagCreation?: boolean
}>(), { canManage: undefined, uiKitDemo: false, inlineTagCreation: false })

const emit = defineEmits<{
  (e: 'edit-tag', tag: TagResponse): void
  (e: 'delete-tag', id: number): void
  (e: 'add-tag', name: string): void
}>()

const workspaceStore = useWorkspaceStore()
const canManage = computed(() => props.canManage ?? workspaceStore.canManageEntities)
const { t } = useI18n()
const getEntityColor = useEntityColor()
const newTagName = ref('')
const creatingTag = ref(false)

function handleAddTag() {
  const name = newTagName.value.trim()
  if (name) {
    emit('add-tag', name)
    newTagName.value = ''
  }
}
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <v-card v-if="canManage && !inlineTagCreation" class="pa-4 rounded-xl border bg-surface" elevation="0">
      <form class="d-flex ga-2 align-center" @submit.prevent="handleAddTag">
        <input
          v-model="newTagName"
          type="text"
          :placeholder="t('tags.newTagPlaceholder')"
          class="quick-input flex-grow-1"
          :disabled="limitReached"
        />
        <v-btn
          type="submit"
          color="primary"
          variant="flat"
          height="38"
          class="text-none font-weight-bold px-4 rounded-lg"
          :disabled="limitReached || !newTagName.trim()"
          :title="limitReached ? t('common.limitReached') : undefined"
        >
          {{ t('tags.addBtn') }}
        </v-btn>
      </form>
    </v-card>

    <div v-if="tags?.length === 0" class="text-center py-12 text-medium-emphasis border rounded-xl bg-surface mt-2">
      <v-icon icon="mdi-tag-outline" size="48" class="mb-2 opacity-50" />
      <div class="text-body-1 font-weight-medium">{{ t('tags.empty') }}</div>
    </div>

    <InlineCreateAction
      v-if="inlineTagCreation && canManage"
      key="tag-create"
      :editing="creatingTag"
      :placeholder="t('tags.newTagPlaceholder')"
      :add-label="t('tags.addBtn')"
      :save-label="t('common.save')"
      :cancel-label="t('common.cancel')"
      :disabled="limitReached"
      appearance="accent"
      @start="creatingTag = true"
      @save="emit('add-tag', $event); creatingTag = false"
      @cancel="creatingTag = false"
    />

    <TransitionGroup :name="inlineTagCreation ? 'ui-kit-entity-row' : undefined" :css="inlineTagCreation" :class="['d-flex flex-column ga-2 mt-2', inlineTagCreation && 'ui-kit-entity-list']" tag="div">
      <div v-for="tag in tags" :key="tag.id" class="tag-item d-flex align-center justify-space-between px-4 py-3 rounded-lg border">
        <div
          class="tag-badge ui-kit-entity-tag text-truncate"
          :style="{
            color: getEntityColor(tag.color),
            backgroundColor: hexToRgba(getEntityColor(tag.color), 0.15)
          }"
        >
          {{ tag.name }}
        </div>

        <div v-if="canManage" :class="['d-flex align-center ga-1', uiKitDemo && 'ui-kit-entity-actions']">
          <v-btn icon="mdi-pencil-outline" size="small" variant="text" :color="uiKitDemo ? undefined : 'medium-emphasis'" :class="uiKitDemo && 'ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-edit'" :aria-label="uiKitDemo ? t('common.edit') : undefined" :title="uiKitDemo ? t('common.edit') : undefined" @click="emit('edit-tag', tag)" />
          <v-btn icon="mdi-trash-can-outline" size="small" variant="text" :color="uiKitDemo ? undefined : 'error'" :class="uiKitDemo && 'ui-kit-ghost-action ui-kit-entity-action ui-kit-entity-action-delete'" :aria-label="uiKitDemo ? t('common.delete') : undefined" :title="uiKitDemo ? t('common.delete') : undefined" @click="emit('delete-tag', tag.id)" />
        </div>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.text-h { color: var(--ui-kit-text-primary); }
.tag-item { background: var(--ui-kit-surface); border-color: rgba(255, 255, 255, 0.05) !important; transition: background 0.15s; }
.tag-item:hover { background: rgba(255, 255, 255, 0.03); }
.quick-input { height: 38px; padding: 0 0.85rem; border-radius: 6px; border: 1px solid var(--ui-kit-border); background: var(--ui-kit-background); color: var(--ui-kit-text-primary); font-size: 0.9rem; outline: none; transition: border-color 0.2s; }
.quick-input:focus { border-color: var(--ui-kit-primary); }

.tag-badge {
  border-radius: 6px;
  padding: 4px 10px;
  font-size: 0.85rem;
  font-weight: 700;
  max-width: 100%;
}
</style>
