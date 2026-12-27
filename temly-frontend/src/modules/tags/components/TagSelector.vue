<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import BaseButton from '@/common/components/BaseButton.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { pickColorForName, hexToRgba } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { TagResponse, CreateTagRequest } from '@/modules/tags/types'
import { useNotificationStore } from '@/common/stores/notification'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { useUserLimits } from '@/modules/limits/composables/useUserLimits'

const props = withDefaults(
  defineProps<{
    modelValue: number[]
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
    allowCreate?: boolean
    hideSearch?: boolean
    // Ограничивает число тегов по лимиту на запись (для фильтров отчётов не нужно)
    limitEntryTags?: boolean
    tags?: TagResponse[]
    maxTags?: number
    menuClass?: string
    createTag?: (tag: CreateTagRequest) => TagResponse
  }>(),
  {
    modelValue: () => [],
    density: 'compact',
    allowCreate: true,
    hideSearch: false,
    limitEntryTags: false
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number[]): void
}>()

const notify = useNotificationStore()
const { t } = useI18n()
const getEntityColor = useEntityColor()
const queryClient = useQueryClient()
const search = ref('')
const isMenuOpen = ref(false)

const { data: loadedTags, isLoading, isError, refetch } = useQuery({
  queryKey: ['tags'],
  queryFn: async () => {
    const res = await api.get<TagResponse[]>('/tags')
    return res.data
  },
  enabled: computed(() => props.tags === undefined)
})

const tags = computed(() => props.tags ?? loadedTags.value)
const { maxTagsPerEntry: userTagLimit } = useUserLimits(() => props.tags === undefined)
const maxTagsPerEntry = computed(() => props.tags === undefined ? userTagLimit.value : props.maxTags ?? null)
const canCreate = computed(() => props.allowCreate && (props.tags === undefined || !!props.createTag))

const isLimitReached = computed(() =>
  props.limitEntryTags && maxTagsPerEntry.value !== null && props.modelValue.length >= maxTagsPerEntry.value
)

const selectedTags = computed(() => {
  if (!tags.value) return []
  return tags.value.filter(t => props.modelValue.includes(t.id))
})

const visibleTags = computed(() => selectedTags.value.slice(0, 2))
const hiddenTagsCount = computed(() => Math.max(0, selectedTags.value.length - 2))

const searchQuery = computed(() => search.value.trim())

const filteredTags = computed(() => {
  if (!tags.value) return []
  const q = searchQuery.value.toLowerCase()
  if (!q) return tags.value
  return tags.value.filter(t => t.name.toLowerCase().includes(q))
})

const hasExactMatch = computed(() => {
  if (!tags.value || !searchQuery.value) return true
  return tags.value.some(t => t.name.toLowerCase() === searchQuery.value.toLowerCase())
})

const createMutation = useMutation({
  mutationFn: async (name: string) => {
    const payload: CreateTagRequest = { name, color: pickColorForName(name) }
    if (props.createTag) return props.createTag(payload)
    const res = await api.post<TagResponse>('/tags', payload)
    return res.data
  },
  onSuccess: (newTag) => {
    if (!props.createTag) queryClient.invalidateQueries({ queryKey: ['tags'] })
    emit('update:modelValue', [...props.modelValue, newTag.id])
    search.value = ''
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('common.errors.server'))
    refreshAfterApiError(queryClient, err)
  }
})
function toggleTag(id: number) {
  if (props.modelValue.includes(id)) {
    emit('update:modelValue', props.modelValue.filter(val => val !== id))
  } else if (!isLimitReached.value) {
    emit('update:modelValue', [...props.modelValue, id])
  }
}

function handleCreate() {
  if (!canCreate.value || isLimitReached.value) return
  if (!searchQuery.value || hasExactMatch.value || createMutation.isPending.value) return
  createMutation.mutate(searchQuery.value)
}
</script>

<template>
  <v-menu
    v-model="isMenuOpen"
    :close-on-content-click="false"
    location="bottom start"
    offset="4"
    min-width="auto"
    :content-class="['entity-selector-menu', menuClass]"
  >
    <template #activator="{ props: menuProps }">
      <div
        v-bind="menuProps"
        class="entity-selector tag-selector"
        :class="[`density-${density}`, { 'is-active': isMenuOpen }]"
      >
        <v-icon icon="mdi-tag-outline" size="18" class="text-medium-emphasis mr-2 flex-shrink-0" />

        <div class="selector-content d-flex align-center flex-nowrap ga-1 flex-grow-1 min-w-0 overflow-hidden">
          <template v-if="selectedTags.length > 0">
            <div
              v-for="tag in visibleTags"
              :key="tag.id"
              class="tag-badge entity-tag d-flex align-center min-w-0 flex-shrink-1"
              :style="{
                color: getEntityColor(tag.color),
                backgroundColor: hexToRgba(getEntityColor(tag.color), 0.15)
              }"
            >
              <span class="text-caption font-weight-bold text-truncate">{{ tag.name }}</span>
            </div>

            <div v-if="hiddenTagsCount > 0" class="tag-badge text-caption font-weight-bold flex-shrink-0" style="background: var(--surface-elevated)">
              +{{ hiddenTagsCount }}
            </div>
          </template>
          <template v-else>
            <span class="text-medium-emphasis text-truncate">{{ placeholder || t('tags.selector.placeholder') }}</span>
          </template>
        </div>

        <v-icon icon="mdi-chevron-down" size="18" class="text-medium-emphasis ml-2 flex-shrink-0" />
      </div>
    </template>

      <v-card
        class="border rounded-lg d-flex flex-column w-100"
        min-width="260"
        max-height="380"
        elevation="6"
      >
      <div v-if="!hideSearch" class="custom-search-wrapper">
        <v-icon icon="mdi-magnify" size="18" class="text-medium-emphasis flex-shrink-0" />
        <input
          v-model="search"
          type="text"
          :maxlength="canCreate ? 50 : undefined"
          :placeholder="canCreate ? t('tags.selector.searchOrCreate') : t('tags.selector.searchOnly')"
          class="custom-search-input"
          autofocus
          @keydown.enter.prevent="handleCreate"
        />
        <span
          v-if="limitEntryTags && maxTagsPerEntry !== null"
          class="tag-limit-counter text-caption flex-shrink-0 ml-2"
          :class="{ 'is-reached': isLimitReached }"
          :title="t('tags.selector.limitReached', { max: maxTagsPerEntry })"
        >
          {{ modelValue.length }}/{{ maxTagsPerEntry }}
        </span>
      </div>

      <div class="overflow-y-auto py-2">
        <LoadingIndicator v-if="!props.tags && isLoading" :size="20" class="pa-4 text-medium-emphasis">{{ t('common.loading') }}</LoadingIndicator>
        <div v-else-if="isError && !tags" class="pa-4 text-center">
          <p>{{ t('common.errors.server') }}</p>
          <BaseButton kind="outlined" size="small" class="mt-2" @click="refetch()">{{ t('common.retry') }}</BaseButton>
        </div>

        <template v-else>
          <div v-if="canCreate && searchQuery && !hasExactMatch && !isLimitReached" class="tag-item create-item px-4 cursor-pointer text-body-2 d-flex align-center min-w-0" @click="handleCreate">
            <v-icon icon="mdi-plus" size="18" color="primary" class="mr-3 flex-shrink-0" />
            <span class="text-truncate">{{ t('tags.selector.createAction', { name: searchQuery }) }}</span>
          </div>

          <div v-if="filteredTags.length === 0 && (!canCreate || !searchQuery || isLimitReached)" class="pa-4 text-center text-medium-emphasis text-caption">
            {{ t('tags.selector.notFound') }}
          </div>

          <div
            v-for="tag in filteredTags"
            :key="tag.id"
            class="tag-item px-4 cursor-pointer d-flex align-center min-w-0"
            :class="{ 'is-disabled': isLimitReached && !modelValue.includes(tag.id) }"
            @click="toggleTag(tag.id)"
          >
            <v-checkbox-btn :model-value="modelValue.includes(tag.id)" density="compact" color="primary" class="mr-2 flex-shrink-0 pointer-events-none" />

            <div
              class="tag-badge-list entity-tag text-truncate"
              :style="{ color: getEntityColor(tag.color), backgroundColor: hexToRgba(getEntityColor(tag.color), 0.15) }"
            >
              {{ tag.name }}
            </div>
          </div>
        </template>
      </div>
    </v-card>
  </v-menu>
</template>

<style scoped>
.min-w-0 { min-width: 0; }
.overflow-hidden { overflow: hidden; }

.density-compact { min-height: 40px; }
.density-comfortable { min-height: 48px; }
.density-default { min-height: 56px; }

.tag-badge {
  border-radius: var(--radius-list-item);
  padding: 2px 8px;
  height: 24px;
  max-width: 120px;
}

.tag-badge-list {
  border-radius: 6px;
  padding: 2px 8px;
  max-width: 140px;
  display: inline-block;
}

.tag-limit-counter { color: var(--text-secondary); font-variant-numeric: tabular-nums; cursor: help; }
.tag-limit-counter.is-reached { color: var(--primary); font-weight: 700; }
.tag-item.is-disabled { opacity: 0.45; cursor: not-allowed; }
.tag-item.is-disabled:hover { background: transparent; }
.create-item { color: var(--primary); }
.pointer-events-none { pointer-events: none; }
</style>
