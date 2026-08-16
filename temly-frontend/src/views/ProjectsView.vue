<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { api } from '@/api/client'
import type { ProjectResponse } from '@/types/api'

const projects = ref<ProjectResponse[]>([])
const newProjectName = ref('')
const error = ref('')

async function fetchProjects() {
  const res = await api.get<ProjectResponse[]>('/projects')
  projects.value = res.data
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
      <button type="submit" class="btn-create">Добавить</button>
    </form>
    <div v-if="error" class="error-msg">{{ error }}</div>

    <ul class="projects-list">
      <li v-for="p in projects" :key="p.id" class="project-item">
        <span>{{ p.name }}</span>
        <button @click="deleteProject(p.id)" class="btn-del">Удалить</button>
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
.btn-create {
  padding: 0.6rem 1.2rem;
  background: var(--accent);
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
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
.btn-del {
  background: transparent;
  color: #ef4444;
  border: 1px solid #ef4444;
  padding: 0.2rem 0.5rem;
  border-radius: 4px;
  cursor: pointer;
}
.error-msg {
  color: #ef4444;
  margin-bottom: 1rem;
}
</style>