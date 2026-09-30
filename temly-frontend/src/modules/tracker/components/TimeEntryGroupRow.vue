<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDurationClock } from '@/modules/tracker/utils/history.ts'
import type { TimerEntryGroupDto, TimeEntryResponse, UpdateTimeEntryRequest } from '@/modules/tracker/types'
import TimeEntryRow from './TimeEntryRow.vue'
import ProjectSelect from '@/modules/projects/components/ProjectSelect.vue'
import DescriptionInput from './DescriptionInput.vue'

const { t } = useI18n()

const props = withDefaults(
  defineProps<{
    group: TimerEntryGroupDto
    allEntries?: TimeEntryResponse[]
  }>(),
  { allEntries: () => [] }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: TimerEntryGroupDto): void
  (e: 'update-group-project', payload: { group: TimerEntryGroupDto; projectId: number | null }): void
  (e: 'update-group-description', payload: { group: TimerEntryGroupDto; description: string | null }): void
  (e: 'continue', entry: TimeEntryResponse): void
}>()

const isExpanded = ref(false)
const isMultiple = computed(() => props.group.entries.length > 1)
const count = computed(() => props.group.entries.length)
const formattedTotalDuration = computed(() => formatDurationClock(props.group.totalDurationSeconds))

function toggleExpand() {
  isExpanded.value = !isExpanded.value
}

function handleContinueGroup() {
  if (props.group.entries.length > 0) {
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
    emit('update-group-project', {
      group: props.group,
      projectId: newProjectId ?? null
    })
  }
}

function onGroupDescriptionSave(newDesc: string) {
  const trimmed = newDesc.trim()
  if (trimmed !== (props.group.description || '')) {
    emit('update-group-description', {
      group: props.group,
      description: trimmed || null
    })
  }
}

</script>

<template>
  <div class="d-flex flex-column ga-1">
    <!-- Одиночная запись -->
    <TimeEntryRow
      v-if="!isMultiple"
      :entry="group.entries[0]"
      :allEntries="allEntries"
      @update="emit('update', $event)"
      @delete="emit('delete-entry', $event)"
      @continue="emit('continue', $event)"
    />

    <!-- Групповой аккордеон на Vuetify v-card -->
    <template v-else>
    <v-card
      variant="flat"
      class="group-header-card pa-3 px-4 rounded-xl"
      :class="{ 'is-open': isExpanded }"
    >
      <!-- 1. Название и счетчик -->
        <div class="d-flex align-center ga-3 min-w-0 cursor-pointer" @click="toggleExpand">
          <!-- Единая кнопка с числом и стрелочкой -->
          <div
            class="group-expand-btn"
            :class="{ 'is-active': isExpanded }"
            :title="t('tracker.expandCollapse')"
            @click.stop="toggleExpand"
          >
            <span class="group-count-number">{{ count }}</span>
            <v-icon
              :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'"
              size="16"
              class="group-expand-icon"
            />
          </div>

          <!-- Поле ввода описания для всей группы -->
          <div class="field-desc-wrapper min-w-0 w-100" @click.stop>
            <DescriptionInput
              :model-value="group.description"
              density="compact"
              :placeholder="t('tracker.noDescription')"
              @save="onGroupDescriptionSave"
            />
          </div>
        </div>

        <!-- 2. Проект (220px) -->
        <div class="field-project-wrapper min-w-0" @click.stop>
          <ProjectSelect
            :model-value="group.projectId"
            density="compact"
            @update:model-value="onGroupProjectChanged"
          />
        </div>

        <!-- 3. Время (Пустое место для сохранения идеальной сетки колонок) (170px) -->
        <div class="min-w-0"></div>

        <!-- 4. Общее время группы (90px) -->
        <div class="d-flex justify-end min-w-0">
          <span class="group-total-time">{{ formattedTotalDuration }}</span>
        </div>

        <!-- 5. Кнопки (80px) -->
      <div class="d-flex align-center justify-end ga-1 min-w-0">
        <v-btn
          icon="mdi-play"
          size="default"
          variant="text"
          color="success"
          :title="t('tracker.continueTask')"
          @click="handleContinueGroup"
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

      <!-- Вложенные строки -->
       <v-expand-transition>
          <div v-if="isExpanded" class="d-flex flex-column ga-1">
          <TimeEntryRow
            v-for="subEntry in group.entries"
            :key="subEntry.id"
            :entry="subEntry"
            :allEntries="allEntries"
            :isSubRow="true"
            @update="emit('update', $event)"
            @delete="emit('delete-entry', $event)"
            @continue="emit('continue', $event)"
          />
        </div>
       </v-expand-transition>
    </template>
  </div>
</template>

<style scoped>
.group-header-card {
  display: grid;
  grid-template-columns: 1fr 200px 260px 115px 90px;
  align-items: center;
  gap: 1.25rem;
  background: var(--code-bg) !important;
  border: 1px solid var(--border);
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
  font-size: 1.05rem;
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
  font-size: 1.2rem;
  color: var(--text-h);
  min-width: 75px;
  text-align: right;
}

.min-w-0 {
  min-width: 0;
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
  line-height: 1;
  flex-shrink: 0;
  user-select: none;
  transition: all 0.2s ease;
}

.group-expand-btn:hover {
  border-color: var(--accent);
  background: var(--accent-bg);
  color: var(--accent);
}

.group-expand-btn.is-active {
  border-color: var(--accent-border);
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

</style>