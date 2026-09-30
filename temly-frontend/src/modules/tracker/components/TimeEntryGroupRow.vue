<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { formatDurationClock } from '@/modules/tracker/utils/history.ts'
import type { TimerEntryGroupDto, TimeEntryResponse, UpdateTimeEntryRequest } from '@/modules/tracker/types'
import TimeEntryRow from './TimeEntryRow.vue'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DescriptionInput from './DescriptionInput.vue'

const { t } = useI18n()
const timer = useTimerStore()

const props = defineProps<{
  group: TimerEntryGroupDto
}>()

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: TimerEntryGroupDto): void
  (e: 'update-group-project', payload: { group: TimerEntryGroupDto; projectId: number | null }): void
  (e: 'update-group-tags', payload: { group: TimerEntryGroupDto; tagIds: number[] }): void
  (e: 'update-group-description', payload: { group: TimerEntryGroupDto; description: string | null }): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'stop', entry: TimeEntryResponse): void
}>()

const isExpanded = ref(false)
const isMultiple = computed(() => props.group.entries.length > 1)
const count = computed(() => props.group.entries.length)

// Проверяем, есть ли среди записей группы запущенный сейчас таймер
const hasRunningEntry = computed(() => props.group.entries.some(e => e.isRunning || !e.endTime))

// Если таймер запущен, суммируем время на лету
const totalSeconds = computed(() => {
  const base = props.group.totalDurationSeconds
  if (hasRunningEntry.value) {
    return base + timer.elapsedSeconds
  }
  return base
})

const formattedTotalDuration = computed(() => formatDurationClock(totalSeconds.value))
const tagIds = computed(() => props.group.tags?.map(t => t.id) || [])

function toggleExpand() { isExpanded.value = !isExpanded.value }

function handleActionGroup() {
  if (props.group.entries.length === 0) return
  if (hasRunningEntry.value) {
    const running = props.group.entries.find(e => e.isRunning || !e.endTime)
    if (running) emit('stop', running)
  } else {
    emit('continue', props.group.entries[0])
  }
}

function handleDeleteGroup() {
  const desc = props.group.description || 'Без описания'
  if (confirm(t('tracker.deleteGroupConfirm', { count: count.value, desc }))) {
    emit('delete-group', props.group)
  }
}

function onGroupProjectChanged(newProjectId: number | null) {
  if (newProjectId !== props.group.projectId) {
    emit('update-group-project', { group: props.group, projectId: newProjectId ?? null })
  }
}

function onGroupTagsChanged(newTagIds: number[]) {
  emit('update-group-tags', { group: props.group, tagIds: newTagIds })
}

function onGroupDescriptionSave(newDesc: string) {
  const trimmed = newDesc.trim()
  if (trimmed !== (props.group.description || '')) {
    emit('update-group-description', { group: props.group, description: trimmed || null })
  }
}
</script>

<template>
  <div class="d-flex flex-column ga-1">
    <TimeEntryRow
      v-if="!isMultiple"
      :entry="group.entries[0]"
      @update="emit('update', $event)"
      @delete="emit('delete-entry', $event)"
      @continue="emit('continue', $event)"
      @stop="emit('stop', $event)"
    />

    <template v-else>
      <v-card
        variant="flat"
        class="group-header-card pa-3 px-4 rounded-xl"
        :class="{ 'is-open': isExpanded, 'is-running-group': hasRunningEntry }"
      >
        <!-- 1. Название и счетчик -->
        <div class="d-flex align-center ga-3 min-w-0 cursor-pointer" @click="toggleExpand">
          <div class="group-expand-btn" :class="{ 'is-active': isExpanded }" :title="t('tracker.expandCollapse')" @click.stop="toggleExpand">
            <span class="group-count-number">{{ count }}</span>
            <v-icon :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'" size="16" class="group-expand-icon" />
          </div>

          <div class="field-desc-wrapper min-w-0 w-100" @click.stop>
            <DescriptionInput
              :model-value="group.description"
              density="compact"
              :placeholder="t('tracker.noDescription')"
              @save="onGroupDescriptionSave"
            />
          </div>
        </div>

        <!-- 2. Клиент -> Проект -->
        <div class="field-project-wrapper min-w-0" @click.stop>
          <ClientProjectSelector
            :model-value="group.projectId"
            density="compact"
            @update:model-value="onGroupProjectChanged"
          />
        </div>

        <!-- 3. Теги -->
        <div class="field-tags-wrapper min-w-0" @click.stop>
          <TagSelector
            :model-value="tagIds"
            density="compact"
            @update:model-value="onGroupTagsChanged"
          />
        </div>

        <!-- 4. Время (пустое место) -->
        <div class="min-w-0"></div>

        <!-- 5. Общее время -->
        <div class="d-flex justify-end min-w-0">
          <span class="group-total-time" :class="{ 'is-running': hasRunningEntry }">
            {{ formattedTotalDuration }}
          </span>
        </div>

        <!-- 6. Действия -->
        <div class="d-flex align-center justify-end ga-1 min-w-0">
          <v-btn
            :icon="hasRunningEntry ? 'mdi-stop' : 'mdi-play'"
            size="default"
            variant="text"
            :color="hasRunningEntry ? 'error' : 'success'"
            :title="hasRunningEntry ? t('tracker.stop') : t('tracker.continueTask')"
            @click="handleActionGroup"
          />
          <v-btn
            icon="mdi-trash-can-outline"
            size="default"
            variant="text"
            color="error"
            :title="t('tracker.deleteGroup')"
            @click="handleDeleteGroup"
          />
        </div>
      </v-card>

      <v-expand-transition>
        <div v-if="isExpanded" class="d-flex flex-column ga-1">
          <TimeEntryRow
            v-for="subEntry in group.entries"
            :key="subEntry.id"
            :entry="subEntry"
            :isSubRow="true"
            @update="emit('update', $event)"
            @delete="emit('delete-entry', $event)"
            @continue="emit('continue', $event)"
            @stop="emit('stop', $event)"
          />
        </div>
      </v-expand-transition>
    </template>
  </div>
</template>

<style scoped>
.group-header-card {
  display: grid;
  grid-template-columns: minmax(150px, 1fr) 200px 180px 240px 90px 80px;
  align-items: center;
  gap: 1.25rem;
  background: var(--code-bg) !important;
  border: 1px solid var(--border);
  transition: all 0.2s ease;
}

.group-header-card:hover { border-color: var(--accent-border); }
.group-header-card.is-open { border-bottom-left-radius: 0 !important; border-bottom-right-radius: 0 !important; }

.text-active {
  color: #22c55e !important;
}

.group-total-time {
  font-family: var(--mono);
  font-weight: 700;
  font-size: 1.2rem;
  color: var(--text-h);
  min-width: 75px;
  text-align: right;
}

.min-w-0 { min-width: 0; }
.cursor-pointer { cursor: pointer; }

.group-expand-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 8px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid var(--border);
  border-radius: 6px;
  color: var(--text-h);
  font-family: var(--mono);
  font-size: 0.9rem;
  font-weight: 700;
  flex-shrink: 0;
  user-select: none;
  transition: all 0.2s ease;
}

.group-expand-btn:hover, .group-expand-btn.is-active {
  border-color: var(--accent);
  background: var(--accent-bg);
  color: var(--accent);
}

.group-expand-icon {
  color: var(--text);
  transition: transform 0.2s ease, color 0.2s ease;
}

.group-expand-btn:hover .group-expand-icon,
.group-expand-btn.is-active .group-expand-icon {
  color: var(--accent);
}

@media (max-width: 1024px) {
  .group-header-card { grid-template-columns: 1fr; gap: 0.5rem; }
}

.group-header-card.is-running-group {
  border-left: 3px solid var(--accent) !important;
  box-shadow: -3px 0 12px rgba(170, 59, 255, 0.25);
}

.group-total-time.is-running {
  color: var(--accent) !important;
  text-shadow: 0 0 10px rgba(170, 59, 255, 0.4);
}
</style>