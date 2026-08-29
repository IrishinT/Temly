<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { ProjectResponse } from '@/modules/projects/types'

const { t } = useI18n()

const props = withDefaults(
  defineProps<{
    modelValue: number | null
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
  }>(),
  {
    density: 'compact'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number | null): void
  (e: 'change', value: number | null): void
}>()


const { data: projects } = useQuery({
  queryKey: ['projects'],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects')
    return res.data
  }
})

const selectedValue = computed({
  get: () => props.modelValue,
  set: (val) => {
    const nextVal = val ?? null
    emit('update:modelValue', nextVal)
    emit('change', nextVal)
  }
})
</script>

<template>
  <v-select
    v-model="selectedValue"
    :items="projects || []"
    item-title="name"
    item-value="id"
    :placeholder="placeholder || t('projects.noProject')"
    :density="density"
    variant="outlined"
    hide-details
    clearable
    class="project-select-field"
  >
    <template #prepend-inner>
      <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis" />
    </template>
  </v-select>
</template>

<style scoped>
.project-select-field :deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 8px;
  font-size: 0.85rem;
  color: var(--text-h);
}

.project-select-field :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.project-select-field :deep(.v-field:hover .v-field__outline) {
  --v-field-border-opacity: 0.5;
}

.project-select-field :deep(.v-select__selection-text) {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>