<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { api } from '@/api/client'
import type { ProjectResponse } from '@/types/api'

const projects = ref<ProjectResponse[]>([])
const newProjectName = ref('')
const error = ref('')
const isLoading = ref(true)

async function fetchProjects() {
  isLoading.value = true
  try {
    const res = await api.get<ProjectResponse[]>('/projects')
    projects.value = res.data
  } catch (err) {
    error.value = 'Ошибка загрузки проектов'
  } finally {
    isLoading.value = false
  }
}

async function createProject() {
  if (!newProjectName.value.trim()) return
  error.value = ''
  try {
    await api.post('/projects', { name: newProjectName.value })
    newProjectName.value = ''
    await fetchProjects()
  } catch (err: any) {
    error.value = err.response?.data?.message || 'Ошибка создания'
  }
}

async function deleteProject(id: number) {
  await api.delete(`/projects/${id}`)
  await fetchProjects()
}

onMounted(fetchProjects)
</script>

<template>
  <div class="projects-view">
    <h2>Управление проектами</h2>

    <form @submit.prevent="createProject" class="add-project-form">
      <input v-model="newProjectName" type="text" placeholder="Название нового проекта" required />
      <v-btn type="submit" color="primary" icon="mdi-plus" size="small" elevation="2" title="Добавить"></v-btn>
    </form>
    <div v-if="error" class="error-msg">{{ error }}</div>

    <div v-if="isLoading" class="loading-state text-medium-emphasis">
      <v-progress-circular indeterminate size="24" class="mr-2" color="primary"></v-progress-circular>
      Загрузка...
    </div>

    <ul class="projects-list">
      <li v-for="p in projects" :key="p.id" class="project-item">
        <span>{{ p.name }}</span>
        <!-- Иконка удаления -->
        <v-btn 
          icon="mdi-trash-can-outline" 
          size="small" 
          variant="text" 
          color="error" 
          title="Удалить"
          @click="deleteProject(p.id)"
        ></v-btn>
      </li>
      <li v-if="projects.length === 0" class="empty-state text-medium-emphasis text-center py-4">
        У вас пока нет проектов.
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