<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import type { ProjectResponse } from '@/modules/projects/types'

const queryClient = useQueryClient()

const { t } = useI18n()
const newProjectName = ref('')
const error = ref('')

// Получение списка (заменяет onMounted, isLoading и ручные запросы)
const { data: projects, isLoading } = useQuery({
  queryKey: ['projects'],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects')
    return res.data
  }
})

// Создание проекта
const createMutation = useMutation({
  mutationFn: (name: string) => api.post('/projects', { name }),
  onSuccess: () => {
    newProjectName.value = ''
    // Проекты устарели, качаем заново
    queryClient.invalidateQueries({ queryKey: ['projects'] })
  },
  onError: (err: any) => {
    error.value = err.response?.data?.message || t('projects.createError')
  }
})

// Удаление проекта
const deleteMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/projects/${id}`),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['projects'] })
  },
  onError: (err: any) => {
    error.value = err.response?.data?.message || t('projects.deleteError')
  }
})

function handleCreate() {
  if (!newProjectName.value.trim()) return
  error.value = ''
  createMutation.mutate(newProjectName.value)
}

function onInputChange() {
  if (error.value) {
    error.value = '' // Скрываем ошибку при новом вводе
  }
}

</script>

<template>
  <div class="projects-view">
    <h2>{{ t('projects.title') }}</h2>

    <form @submit.prevent="handleCreate" class="add-project-form">
      <input 
        v-model="newProjectName" 
        type="text" 
        :placeholder="t('projects.newProjectPlaceholder')" 
        required 
        :disabled="createMutation.isPending.value"
        @input="onInputChange"
      />
      <v-btn 
        type="submit" 
        color="primary" 
        icon="mdi-plus" 
        size="small" 
        elevation="2" 
        :title="t('projects.add')"
        :loading="createMutation.isPending.value"
      ></v-btn>
    </form>
    
    <v-slide-y-transition>
      <v-alert
        v-if="error"
        type="error"
        variant="tonal"
        density="compact"
        closable
        icon="mdi-alert-circle-outline"
        class="mb-4 rounded-lg custom-error-alert"
        @click:close="error = ''"
      >
        <span class="text-body-2 font-weight-medium">{{ error }}</span>
      </v-alert>
    </v-slide-y-transition>

    <div v-if="isLoading" class="loading-state text-medium-emphasis">
      <v-progress-circular indeterminate size="24" class="mr-2" color="primary"></v-progress-circular>
      {{ t('projects.loading') }}
    </div>

    <ul class="projects-list">
      <li v-for="p in projects" :key="p.id" class="project-item">
        <span>{{ p.name }}</span>
        <v-btn 
          icon="mdi-trash-can-outline" 
          size="small" 
          variant="text" 
          color="error" 
          :title="t('projects.delete')"
          :disabled="deleteMutation.isPending.value"
          @click="deleteMutation.mutate(p.id)"
        ></v-btn>
      </li>
      <li v-if="projects?.length === 0" class="empty-state text-medium-emphasis text-center py-4">
        {{ t('projects.empty') }}
      </li>
    </ul>


    
  </div>
</template>

<style scoped>
.projects-view {
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 1.5rem;
}
.add-project-form {
  display: flex;
  gap: 1rem;
  margin: 1.5rem 0 1rem;
}
input {
  flex: 1;
  padding: 0.6rem;
  border-radius: 4px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  transition: border-color 0.2s;
}
input:focus {
  border-color: var(--accent);
}
input:disabled {
  opacity: 0.7;
}

.projects-list {
  list-style: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.project-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.75rem 1rem;
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 6px;
}
.error-msg {
  color: #ef4444;
  margin-bottom: 1rem;
}
.loading-state {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem;
}
</style>