<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { RouterView, RouterLink } from 'vue-router'

const auth = useAuthStore()
</script>

<template>
  <div class="app-container">
    <header v-if="auth.isAuthenticated" class="navbar">
      <div class="logo">⏳ <strong>Temly</strong></div>
      <nav class="nav-links">
        <RouterLink to="/">Таймер</RouterLink>
        <RouterLink to="/projects">Проекты</RouterLink>
      </nav>
      <div class="user-menu">
        <span>{{ auth.user?.email }}</span>
        <button class="btn-logout" @click="auth.logout()">Выйти</button>
      </div>
    </header>

    <main class="content">
      <RouterView />
    </main>
  </div>
</template>

<!-- Внутри src/App.vue в секции <style scoped> -->
<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.75rem 2rem;
  background: var(--code-bg);
  border-bottom: 1px solid var(--border);
}

.logo {
  font-size: 1.2rem;
}

.nav-links {
  display: flex;
  gap: 1.5rem;
}

.nav-links a {
  text-decoration: none;
  color: var(--text);
  font-weight: 500;
  padding: 0.25rem 0.5rem;
  border-radius: 6px;
  transition: all 0.2s;
}

.nav-links a.router-link-active {
  color: var(--accent);
  background: var(--accent-bg);
}

.user-menu {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.btn-logout {
  background: transparent;
  border: 1px solid var(--border);
  color: var(--text);
  padding: 0.35rem 0.75rem;
  border-radius: 6px;
  cursor: pointer;
}

.btn-logout:hover {
  border-color: var(--accent);
  color: var(--accent);
}

/* Расширяем рабочую область до 1200px */
.content {
  flex: 1;
  padding: 2rem 1.5rem;
  max-width: 1200px; /* Было 900px */
  margin: 0 auto;
  width: 100%;
  box-sizing: border-box;
}
</style>