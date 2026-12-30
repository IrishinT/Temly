<script setup lang="ts">
import { watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import { i18n } from '@/common/locales'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import AppSidebar from '@/common/components/AppSidebar.vue'
import AppSnackbar from '@/common/components/AppSnackbar.vue'
import PendingInviteDialog from '@/modules/workspace/components/PendingInviteDialog.vue'

const auth = useAuthStore()
const timer = useTimerStore()
const route = useRoute()

const pageTitleKeys: Record<string, string> = {
  tracker: 'tracker',
  dashboard: 'dashboard',
  reports: 'reports',
  projects: 'projects',
  team: 'team',
  settings: 'settings',
  'workspace-journal': 'workspaceJournal',
  profile: 'profile',
  login: 'login',
  register: 'register',
  'forgot-password': 'forgotPassword',
  'reset-password': 'resetPassword',
  'verify-email': 'verifyEmail',
  'cancel-account-closure': 'cancelAccountClosure'
}

watch(
  [() => auth.isAppInitialized, () => auth.isAuthenticated],
  ([isInitialized, isAuthenticated]) => {
    if (!isInitialized) return
    if (isAuthenticated) void timer.checkActiveTimer()
    else timer.resetLocalState()
  },
  { immediate: true }
)

watch(
  [() => route.name, () => i18n.global.locale.value, () => timer.isRunning, () => timer.elapsedSeconds],
  () => {
    const key = typeof route.name === 'string' ? pageTitleKeys[route.name] : undefined
    const pageTitle = key ? i18n.global.t(`pageTitles.${key}`) : ''
    const title = pageTitle ? `${pageTitle} | Temly` : 'Temly'
    document.title = timer.isRunning ? `${formatDurationClock(timer.elapsedSeconds)} | ${title}` : title
  },
  { immediate: true }
)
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
  background: var(--background);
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
