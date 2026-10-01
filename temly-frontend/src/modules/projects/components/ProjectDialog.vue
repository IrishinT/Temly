<script setup lang="ts">
import { ref, watch } from 'vue'
import type { ProjectResponse, UpdateProjectRequest } from '@/modules/projects/types'

const props = defineProps<{
  modelValue: boolean
  project: ProjectResponse | null
  loading?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: boolean): void
  (e: 'save', payload: UpdateProjectRequest): void
}>()

const name = ref('')

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen && props.project) {
      name.value = props.project.name
    } else {
      name.value = ''
    }
  }
)

function handleSave() {
  if (!name.value.trim() || !props.project) return
  emit('save', {
    name: name.value.trim(),
    clientId: props.project.clientId // сохраняем текущую привязку
  })
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="480" @update:model-value="emit('update:modelValue', $event)">
    <v-card class="bg-surface border rounded-xl pa-2">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold">
        Редактировать проект
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-5">
        <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">Название проекта</label>
        <input
          v-model="name"
          type="text"
          class="custom-input"
          autofocus
          @keydown.enter="handleSave"
        />
        <!-- Место для будущих настроек проекта (биллинг, участники и т.д.) -->
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-0 d-flex justify-end ga-3">
        <v-btn variant="text" class="text-none font-weight-medium px-4" :disabled="loading" @click="emit('update:modelValue', false)">
          Отмена
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          class="text-none font-weight-bold px-6 rounded-lg"
          :loading="loading"
          :disabled="!name.trim()"
          @click="handleSave"
        >
          Сохранить
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.custom-input {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}
.custom-input:focus { border-color: var(--accent); }
</style>