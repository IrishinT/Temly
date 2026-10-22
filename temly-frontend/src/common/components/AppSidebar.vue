<script setup lang="ts">
import { ref, watch } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { ProjectResponse } from '@/modules/projects/types'
import WorkspaceSelector from '@/modules/workspace/components/WorkspaceSelector.vue'
import { useI18n } from 'vue-i18n'
import { localeOptions, currentLocaleMeta, setLocale } from '@/common/locales'

const auth = useAuthStore()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()

const isRail = ref(false)

const { locale, t } = useI18n()
const isReloading = ref(false)

watch(
  () => auth.isAuthenticated,
  async (isAuth) => {
    if (isAuth) {
      await workspaceStore.fetchWorkspaces()
    }
  },
  { immediate: true }
)

function prefetchProjects() {
  if (!workspaceStore.canManageEntities) return

  queryClient.prefetchQuery({
    queryKey: ['projects'],
    queryFn: async () => {
      const res = await api.get<ProjectResponse[]>('/projects')
      return res.data
    }
  })
}

function changeLanguage(code: string) {
  // Меняем currentLocale.value на locale.value
  if (code === locale.value || isReloading.value) return
  
  isReloading.value = true
  setLocale(code)
}

</script>

<template>
  <v-navigation-drawer
    v-if="auth.isAuthenticated"
    :rail="isRail"
    permanent
    class="sidebar-drawer"
  >
    <!-- Шапка сайдбара (Логотип и кнопка сворачивания) -->
    <div v-if="isRail" class="d-flex justify-center py-2">
      <v-btn
        icon="mdi-menu"
        variant="text"
        @click="isRail = false"
      ></v-btn>
    </div>

    <!-- В развернутом состоянии: логотип, кнопка сворачивания и меню пространств -->
    <div v-else class="sidebar-header pb-2">
      <div class="d-flex align-center justify-space-between px-3 py-2">
        <span class="text-h6 font-weight-bold">Temly</span>
        <v-btn
          icon="mdi-chevron-left"
          variant="text"
          size="small"
          @click="isRail = true"
        ></v-btn>
      </div>

      <!-- Вынесенный селектор пространства -->
      <WorkspaceSelector />
    </div>

    <v-divider></v-divider>

    <!-- Основное меню -->
    <v-list density="compact" nav slim class="mt-2">
      <!-- Секция Трекинг -->
      <v-list-subheader v-show="!isRail" class="text-caption font-weight-bold">
        {{ t('sidebar.tracking') }}
      </v-list-subheader>
      <v-list-item
        to="/"
        prepend-icon="mdi-timer-outline"
        :title="t('sidebar.timer')"
        color="primary"
      ></v-list-item>

      <v-list-item
        v-if="workspaceStore.canViewLive"
        to="/live"
        :title="t('sidebar.live')"
        color="primary"
      >
        <template #prepend>
          <div class="live-icon-wrapper">
            <v-icon icon="mdi-broadcast" color="#22c55e" size="24" class="live-icon" />
          </div>
        </template>
      </v-list-item>
      
      <v-list-item
        to="/dashboard"
        prepend-icon="mdi-chart-box-outline"
        :title="t('sidebar.dashboard')"
        color="primary"
      ></v-list-item>

      <v-list-item
        v-if="workspaceStore.canViewReports"
        to="/reports"
        prepend-icon="mdi-file-tree-outline"
        :title="t('sidebar.reports')"
        color="primary"
      ></v-list-item>

      <!-- Секция Пространство -->
      <v-list-subheader v-show="!isRail" class="text-caption font-weight-bold mt-2">
        {{ t('sidebar.space') }}
      </v-list-subheader>
      <v-list-item
        v-if="workspaceStore.canManageEntities"
        to="/projects"
        prepend-icon="mdi-folder-outline"
        :title="t('sidebar.projects')"
        color="primary"
        @mouseenter="prefetchProjects"
      ></v-list-item>
      
      <v-list-item
        to="/workspace/team"
        prepend-icon="mdi-account-group-outline"
        :title="t('sidebar.team')"
        color="primary"
      ></v-list-item>

      <v-list-item
        to="/workspace/settings"
        prepend-icon="mdi-cog-outline"
        :title="t('sidebar.settings')"
        color="primary"
      ></v-list-item>
    </v-list>

    <!-- Нижняя часть (Пользователь и выход) -->
    <template v-slot:append>
      <v-divider></v-divider>
      <v-list density="compact" nav slim>
        <!-- Выпадающее меню выбора языка -->
        <v-menu location="end" offset="10">
          <template v-slot:activator="{ props }">
            <v-list-item
              v-bind="props"
              class="text-medium-emphasis"
              link
            >
              <!-- Кладем флаг и текст в один flex-контейнер -->
              <v-list-item-title class="d-flex align-center ga-3">
                <img v-if="currentLocaleMeta.flag" :src="currentLocaleMeta.flag" alt="" class="lang-flag" />
                <v-icon v-else icon="mdi-translate" size="18" />
                <span>{{ currentLocaleMeta.label }}</span>
              </v-list-item-title>
              
              <template v-slot:append v-if="!isRail">
                <v-icon icon="mdi-chevron-right" size="16" class="opacity-50" />
              </template>
            </v-list-item>
          </template>

          <v-list density="compact" nav class="bg-surface border rounded-lg" min-width="150">
            <v-list-item
              v-for="lang in localeOptions"
              :key="lang.code"
              :active="lang.code === locale"
              :disabled="isReloading"
              color="primary"
              link
              @click="changeLanguage(lang.code)"
            >
              <v-list-item-title class="d-flex align-center ga-3 lang-menu-title">
                <img v-if="lang.flag" :src="lang.flag" alt="" class="lang-flag" />
                <v-icon v-else icon="mdi-translate" size="18" />
                <span>{{ lang.label }}</span>
              </v-list-item-title>
            </v-list-item>
          </v-list>
        </v-menu>

        <v-list-item
          to="/profile"
          color="primary"
          class="text-medium-emphasis"
          link
        >
          <template #prepend>
            <v-avatar color="var(--accent-bg)" size="26" class="mr-3">
              <span class="text-primary font-weight-bold" style="font-size: 0.75rem;">
                {{ auth.initials }}
              </span>
            </v-avatar>
          </template>
          <v-list-item-title class="font-weight-medium">
            {{ auth.fullName }}
          </v-list-item-title>
        </v-list-item>
      </v-list>
    </template>
  </v-navigation-drawer>
</template>

<style scoped>
/* Меню языка вынесено в оверлей за пределы сайдбара, правило .sidebar-drawer на него не действует */
.lang-menu-title {
  line-height: 1.4 !important;
  overflow: visible !important;
}

.lang-flag {
  width: 22px;
  height: 15px;
  object-fit: cover;
  border-radius: 2px;
}

.sidebar-drawer {
  background: var(--code-bg) !important;
  border-right: 1px solid var(--border) !important;
}

.sidebar-drawer :deep(.v-list-item-title),
.sidebar-drawer :deep(.v-list-subheader__text) {
  line-height: 1.4 !important;
  overflow: visible !important;
}

.text-error {
  color: #ef4444 !important;
}

.live-icon-wrapper {
  margin-inline-end: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
}

.live-icon {
  animation: broadcast-pulse 1.5s ease-in-out infinite alternate;
  transform-origin: center center;
}

@keyframes broadcast-pulse {
  0% {
    filter: drop-shadow(0 0 2px rgba(34, 197, 94, 0.2));
    opacity: 0.65;
    transform: scale(0.9);
  }
  100% {
    filter: drop-shadow(0 0 8px rgba(34, 197, 94, 0.8));
    opacity: 1;
    transform: scale(1.1);
  }
}

</style>