<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import type { WorkspaceSwitcherOption } from '../types'

const { t } = useI18n()

const props = defineProps<{
  workspaces: WorkspaceSwitcherOption[]
  activeId: number
  switching?: boolean
}>()

const activeWorkspace = computed(() => props.workspaces.find(item => item.id === props.activeId))

const emit = defineEmits<{
  select: [id: number]
  create: []
}>()
</script>

<template>
  <v-menu>
    <template #activator="{ props }">
      <BaseButton
        v-bind="props"
        class="workspace-switcher-trigger"
        kind="secondary"
        block
        style="--primary-button-padding: var(--space-3)"
        :ripple="false"
        :disabled="switching"
        :aria-label="`${t('workspace.selectWorkspace')}: ${activeWorkspace?.title ?? ''}`"
      >
        <span class="workspace-switcher-content ga-2">
          <v-icon :icon="activeWorkspace?.personal ? 'mdi-account-outline' : 'mdi-domain'" color="primary" size="18" aria-hidden="true" />
          <span class="workspace-switcher-title">{{ activeWorkspace?.title }}</span>
          <v-icon icon="mdi-chevron-down" size="18" aria-hidden="true" />
        </span>
      </BaseButton>
    </template>
    <v-card class="selection-menu workspace-switcher-menu mt-1" elevation="8">
      <v-list density="compact" class="ui-type-menu">
        <v-list-subheader class="ui-type-card-title text-h">{{ t('workspace.yourWorkspaces') }}</v-list-subheader>
        <v-list-item
          v-for="workspace in workspaces"
          :key="workspace.id"
          :disabled="switching"
          :active="workspace.id === activeId"
          color="primary"
          @click="emit('select', workspace.id)"
        >
          <template #title>
            <span class="d-flex align-center ga-2">
              <v-icon :icon="workspace.personal ? 'mdi-account-outline' : 'mdi-domain'" :color="workspace.id === activeId ? 'primary' : undefined" aria-hidden="true" />
              <span>{{ workspace.title }}</span>
            </span>
          </template>
          <template #append><v-icon v-if="workspace.id === activeId" icon="mdi-check" color="primary" size="18" /></template>
        </v-list-item>
        <v-divider class="my-1" />
        <div class="px-2 pb-2 pt-1">
          <BaseButton block kind="primary" prepend-icon="mdi-plus" @click="emit('create')">
            {{ t('workspace.newWorkspace') }}
          </BaseButton>
        </div>
      </v-list>
    </v-card>
  </v-menu>
</template>

<style scoped>
.workspace-switcher-menu { min-width: var(--workspace-menu-min-width); }
.workspace-switcher-trigger :deep(.v-btn__content) { width: 100%; }
.workspace-switcher-content { display: flex; width: 100%; min-width: 0; align-items: center; text-align: left; }
.workspace-switcher-title { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.workspace-switcher-trigger,
.workspace-switcher-trigger:hover,
.workspace-switcher-trigger:active { transition: none !important; transform: none !important; }
</style>
