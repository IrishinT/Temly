<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useInfiniteQuery, useQuery } from '@tanstack/vue-query'
import { useIntersectionObserver } from '@vueuse/core'
import TimeEntryAuditContent from './TimeEntryAuditContent.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import { useI18n } from 'vue-i18n'
import { getApiErrorStatus } from '@/common/api/errors'
import { api } from '@/common/api/client'
import type {
  TimeEntryAuditEvent,
  TimeEntryAuditPage,
  TimeEntryResponse
} from '@/modules/tracker/types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const PAGE_SIZE = 10

const props = defineProps<{
  modelValue: boolean
  entry: TimeEntryResponse
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const open = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})
const scrollContainer = ref<HTMLElement | null>(null)
const loadMoreMarker = ref<HTMLElement | null>(null)
const nearEnd = ref(false)

const projectsQuery = useQuery({
  queryKey: computed(() => ['projects', 'all', workspaceStore.activeWorkspaceId]),
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects?includeArchived=true')).data,
  enabled: computed(() => props.modelValue && workspaceStore.canViewTimeEntryAudit),
  staleTime: 60_000
})
const projectsById = computed(() => new Map(projectsQuery.data.value?.map(project => [project.id, project])))

const tagsQuery = useQuery({
  queryKey: computed(() => ['tags', workspaceStore.activeWorkspaceId]),
  queryFn: async () => (await api.get<TagResponse[]>('/tags')).data,
  enabled: computed(() => props.modelValue && workspaceStore.canViewTimeEntryAudit),
  staleTime: 60_000
})
const tagsById = computed(() => new Map([...props.entry.tags, ...(tagsQuery.data.value ?? [])].map(tag => [tag.id, tag])))

const query = useInfiniteQuery({
  queryKey: computed(() => ['time-entry-audit', workspaceStore.activeWorkspaceId, props.entry.id]),
  initialPageParam: 0,
  queryFn: async ({ pageParam }) => {
    const response = await api.get<TimeEntryAuditPage>(`/timer/${props.entry.id}/audit`, {
      params: { page: pageParam, size: PAGE_SIZE }
    })
    return response.data
  },
  getNextPageParam: (lastPage, allPages, requestedPage) => {
    const { number, totalPages } = lastPage.page
    const nextPage = number + 1
    if (number !== requestedPage || nextPage >= totalPages || lastPage.content.length === 0) return undefined
    const previousIds = new Set(allPages.slice(0, -1).flatMap(page => page.content.map(event => event.id)))
    if (lastPage.content.every(event => previousIds.has(event.id))) return undefined
    return nextPage
  },
  enabled: computed(() => props.modelValue && workspaceStore.canViewTimeEntryAudit),
  staleTime: 0
})

const events = computed(() => {
  const uniqueEvents = new Map<number, TimeEntryAuditEvent>()
  query.data.value?.pages.forEach(page => page.content.forEach(event => uniqueEvents.set(event.id, event)))
  return [...uniqueEvents.values()]
})
const denied = computed(() => getApiErrorStatus(query.error.value) === 403)
const entryTitle = computed(() => props.entry.description?.trim() || t('tracker.noDescription'))
useIntersectionObserver(loadMoreMarker, ([entry]) => {
  nearEnd.value = entry?.isIntersecting ?? false
}, { root: scrollContainer, rootMargin: '0px 0px 120px' })

watch([open, nearEnd, query.isFetching, query.hasNextPage], ([isOpen, isNearEnd, isFetching, hasNext]) => {
  if (isOpen && workspaceStore.canViewTimeEntryAudit && isNearEnd && !isFetching && hasNext && !query.isFetchNextPageError.value) {
    nearEnd.value = false
    void query.fetchNextPage({ cancelRefetch: false })
  }
}, { flush: 'post' })

function projectName(id: number) {
  const project = projectsById.value.get(id)
  const currentEntry = id === props.entry.projectId ? props.entry : null
  const clientName = project ? project.clientName : currentEntry?.clientName
  const name = project?.name ?? currentEntry?.projectName ?? `#${id}`
  return clientName ? `${clientName} / ${name}` : name
}
</script>

<template>
  <v-overlay
    v-model="open"
    location="right top"
    scroll-strategy="block"
    transition="slide-x-reverse-transition"
    :opacity="0.2"
    width="560"
    height="100vh"
    max-width="100vw"
    class="audit-overlay"
    role="dialog"
    aria-modal="true"
    :aria-label="t('tracker.audit.title')"
  >
    <div class="audit-layout audit-drawer">
      <TimeEntryAuditContent
        @scroll-root="scrollContainer = $event"
        :title="entryTitle"
        :start-time="entry.startTime"
        :events="events"
        :loading="query.isLoading.value"
        :error="query.isError.value"
        :denied="denied"
        :project-name="projectName"
        :tag-name="id => tagsById.get(id)?.name ?? `#${id}`"
        @close="open = false"
        @retry="query.refetch()"
      >
        <v-alert v-if="query.isFetchNextPageError.value" color="semantic-warning" variant="tonal" class="mt-4">
          {{ t('tracker.audit.loadMoreError') }}
          <template #append>
            <BaseButton kind="ghost" size="small" @click="query.fetchNextPage()">{{ t('tracker.audit.retry') }}</BaseButton>
          </template>
        </v-alert>
        <div v-if="query.hasNextPage.value" :key="query.data.value?.pages.length" ref="loadMoreMarker" class="audit-load-marker">
          <LoadingIndicator v-if="query.isFetchingNextPage.value" :size="20">{{ t('tracker.audit.loadingMore') }}</LoadingIndicator>
        </div>
      </TimeEntryAuditContent>
    </div>
  </v-overlay>
</template>

<style scoped>
.audit-layout { display: flex; flex-direction: column; width: 100%; height: 100%; max-width: 100vw; background: var(--surface); border-left: 1px solid var(--border); }
.audit-load-marker { min-height: 40px; margin-top: var(--space-2); color: var(--text-secondary); font-size: var(--type-secondary-size); }
</style>
