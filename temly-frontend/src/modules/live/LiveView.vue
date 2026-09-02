<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const canAccess = computed(() => {
  return !workspaceStore.isCurrentPersonal && workspaceStore.canManageWorkspace
})
</script>

<template>
  <div class="live-view">
    <!-- Защитная заглушка при отсутствии прав -->
    <v-card
      v-if="!canAccess"
      class="pa-10 border rounded-xl bg-surface text-center"
      elevation="0"
    >
      <v-icon icon="mdi-shield-lock-outline" size="56" color="error" class="mb-3 opacity-60" />
      <h3 class="text-h6 font-weight-bold mb-2">{{ t('live.accessDeniedTitle') }}</h3>
      <p class="text-body-2 text-medium-emphasis mb-0" style="max-width: 480px; margin: 0 auto;">
        {{ t('live.accessDeniedDesc') }}
      </p>
    </v-card>

    <div v-else>
      <header class="mb-6">
        <h2 class="d-flex align-center ga-2 mb-1">
          <v-icon icon="mdi-broadcast" color="#22c55e" size="28" />
          <span>{{ t('live.title') }}</span>
        </h2>
        <p class="text-caption text-medium-emphasis mb-0">{{ t('live.subtitle') }}</p>
      </header>

      <!-- потом сделаю -->
    </div>
  </div>
</template>

<style scoped>
.live-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
}
</style>