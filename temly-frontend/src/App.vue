<script setup lang="ts">
import { RouterView, useRoute } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'
import AppSidebar from '@/common/components/AppSidebar.vue'
import AppSnackbar from '@/common/components/AppSnackbar.vue'
import PendingInviteDialog from '@/modules/workspace/components/PendingInviteDialog.vue'

const auth = useAuthStore()
const route = useRoute()
</script>

<template>
  <div class="app-container">
    <!-- Полноэкранный лоадер инициализации сессии -->
    <div v-if="!auth.isAppInitialized" class="app-loading-screen">
      <v-progress-circular indeterminate color="primary" size="48" width="4" />
    </div>

    <!-- Основной интерфейс приложения -->
    <v-theme-provider
      v-else
      :theme="route.name === 'ui-kit' ? 'uiKitManrope' : undefined"
      :with-background="route.name === 'ui-kit'"
      :class="{ 'ui-kit-theme-shell': route.name === 'ui-kit' }"
    >
      <v-layout class="fill-height">
        <AppSidebar v-if="auth.isAuthenticated" />

        <v-main>
          <div class="content" :class="{ 'auth-page': !auth.isAuthenticated }">
            <RouterView />
          </div>
        </v-main>
      </v-layout>
    </v-theme-provider>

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
  background: var(--bg);
}

.fill-height {
  height: 100%;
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

.ui-kit-theme-shell {
  display: flex;
  flex: 1;
  min-height: 100vh;
  width: 100%;
}
</style>
