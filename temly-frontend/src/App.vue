<script setup lang="ts">
import { RouterView } from 'vue-router'
import AppSidebar from '@/common/components/AppSidebar.vue'
import AppSnackbar from '@/common/components/AppSnackbar.vue'

</script>

<template>
  <div class="app-container">
    <v-layout class="fill-height">
      <!-- Наш компонент сайдбара -->
      <AppSidebar />

      <!-- Основной контент -->
      <v-main>
        <div class="content">
          <RouterView />
        </div>
      </v-main>
    </v-layout>

    <AppSnackbar />
  </div>
</template>

<!-- Внутри src/App.vue в секции <style scoped> -->
<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.fill-height {
  height: 100%;
}

/* Расширяем рабочую область до 1200px */
.content {
  flex: 1;
  padding: 2rem 1.5rem;
  max-width: 1380px;
  margin: 0 auto;
  width: 100%;
  box-sizing: border-box;
}
</style>