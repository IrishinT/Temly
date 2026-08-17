<script setup lang="ts">
import { ref, computed } from 'vue'
import { formatDurationClock } from '@/utils/history'
import type { ProjectResponse, TimeEntryResponse, UpdateTimeEntryRequest } from '@/types/api'
import type { HistoryEntryGroup } from '@/types/history'
import TimeEntryRow from './TimeEntryRow.vue'

const props = withDefaults(
  defineProps<{
    group: HistoryEntryGroup
    projects: ProjectResponse[]
    allEntries?: TimeEntryResponse[]
  }>(),
  {
    allEntries: () => []
  }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: HistoryEntryGroup): void
  (e: 'continue', entry: TimeEntryResponse): void
}>()

const isExpanded = ref(false)
const isMultiple = computed(() => props.group.items.length > 1)
const count = computed(() => props.group.items.length)
const formattedTotalDuration = computed(() => formatDurationClock(props.group.totalDuration))
const currentProject = computed(() => props.projects.find((p) => p.id === props.group.projectId))

function toggleExpand() {
  isExpanded.value = !isExpanded.value
}

function handleContinueGroup() {
  if (props.group.items.length > 0) {
    emit('continue', props.group.items[0])
  }
}

function handleDeleteGroup() {
  const desc = props.group.description || 'Без описания'
  if (confirm(`Удалить все ${count.value} записи задачи "${desc}"?`)) {
    emit('delete-group', props.group)
  }
}
</script>

<template>
  <div class="d-flex flex-column ga-1">
    <!-- Одиночная запись -->
    <TimeEntryRow
      v-if="!isMultiple"
      :entry="group.items[0]"
      :projects="projects"
      :allEntries="allEntries"
      @update="emit('update', $event)"
      @delete="emit('delete-entry', $event)"
      @continue="emit('continue', $event)"
    />

    <!-- Групповой аккордеон на Vuetify v-card -->
    <template v-else>
      <v-card
        variant="flat"
        class="group-header-card pa-2 px-3 rounded-lg"
        :class="{ 'is-open': isExpanded }"
      >
        <div class="d-flex align-center ga-2 flex-grow-1 min-w-0">
          <v-btn
            :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'"
            size="x-small"
            variant="text"
            color="var(--text)"
            @click="toggleExpand"
          />

          <v-chip size="x-small" variant="flat" color="var(--card-bg)" class="font-weight-bold cursor-pointer" @click="toggleExpand">
            {{ count }}
          </v-chip>

          <span
            class="group-title cursor-pointer"
            :class="{ 'desc-empty': !group.description }"
            @click="toggleExpand"
          >
            {{ group.description || 'Без описания' }}
          </span>
        </div>

        <div class="flex-shrink-0 min-w-130">
          <v-chip
            v-if="currentProject"
            size="small"
            color="var(--accent)"
            variant="tonal"
            prepend-icon="mdi-folder-outline"
            class="font-weight-medium"
          >
            {{ currentProject.name }}
          </v-chip>
        </div>

        <div class="d-flex align-center ga-4 flex-shrink-0">
          <span class="group-total-time">{{ formattedTotalDuration }}</span>

          <div class="d-flex align-center ga-1">
            <v-btn
              icon="mdi-play"
              size="small"
              variant="text"
              color="success"
              title="Продолжить задачу"
              @click="handleContinueGroup"
            />
            <v-btn
              icon="mdi-trash-can-outline"
              size="small"
              variant="text"
              color="error"
              title="Удалить группу"
              @click="handleDeleteGroup"
            />
          </div>
        </div>
      </v-card>

      <!-- Вложенные строки -->
      <div v-if="isExpanded" class="d-flex flex-column ga-1" v-auto-animate>
        <TimeEntryRow
          v-for="subEntry in group.items"
          :key="subEntry.id"
          :entry="subEntry"
          :projects="projects"
          :allEntries="allEntries"
          :isSubRow="true"
          @update="emit('update', $event)"
          @delete="emit('delete-entry', $event)"
          @continue="emit('continue', $event)"
        />
      </div>
    </template>
  </div>
</template>

<style scoped>
.group-header-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--code-bg) !important;
  border: 1px solid var(--border);
  gap: 1rem;
  transition: all 0.2s ease;
}

.group-header-card:hover {
  border-color: var(--accent-border);
}

.group-header-card.is-open {
  border-bottom-left-radius: 0 !important;
  border-bottom-right-radius: 0 !important;
}

.group-title {
  color: var(--text-h);
  font-weight: 600;
  font-size: 0.95rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.desc-empty {
  color: var(--text);
  font-style: italic;
}

.group-total-time {
  font-family: var(--mono);
  font-weight: 700;
  font-size: 1rem;
  color: var(--text-h);
  min-width: 75px;
  text-align: right;
}

.min-w-130 {
  min-width: 130px;
}

.cursor-pointer {
  cursor: pointer;
}

@media (max-width: 768px) {
  .group-header-card {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>