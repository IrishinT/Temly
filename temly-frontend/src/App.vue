<script setup lang="ts">
import { RouterView } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'
import AppSidebar from '@/common/components/AppSidebar.vue'
import AppSnackbar from '@/common/components/AppSnackbar.vue'
import PendingInviteDialog from '@/modules/workspace/components/PendingInviteDialog.vue'

const auth = useAuthStore()
</script>

<template>
  <div class="app-container">
    <!-- Полноэкранный лоадер инициализации сессии -->
    <div v-if="!auth.isAppInitialized" class="app-loading-screen">
      <v-progress-circular indeterminate color="primary" size="48" width="4" />
    </div>

    <!-- Основной интерфейс приложения -->
    <v-layout v-else class="app-layout">
      <AppSidebar v-if="auth.isAuthenticated" />

      <v-main>
        <div class="content" :class="{ 'auth-page': !auth.isAuthenticated }">
          <RouterView />
        </div>
      </v-main>
    </v-layout>
    <PendingInviteDialog />
    <AppSnackbar />
  </div>
</template>

<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-loading-screen {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--ui-kit-background);
}

.app-layout {
  flex: 1;
  min-width: 0;
}

.app-layout > .v-main {
  min-width: 0;
}

.content {
  flex: 1;
  padding: 2rem 1.5rem;
  max-width: 1380px;
  margin: 0 auto;
  width: 100%;
  box-sizing: border-box;
}

.content.auth-page {
  max-width: 100%;
  padding: 1rem;
}
</style>
