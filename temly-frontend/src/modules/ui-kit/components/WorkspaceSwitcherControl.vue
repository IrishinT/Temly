<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import UiKitButton from '@/common/components/UiKitButton.vue'
import type { WorkspaceSwitcherOption } from '../workspaceUiKitTypes'

const { t } = useI18n()

defineProps<{
  workspaces: WorkspaceSwitcherOption[]
  activeId: number
  switching?: boolean
}>()

const emit = defineEmits<{
  select: [id: number]
  create: []
}>()
</script>

<template>
  <v-menu>
    <template #activator="{ props }">
      <UiKitButton v-bind="props" kind="secondary" :loading="switching" :disabled="switching" append-icon="mdi-chevron-down">
        <template #prepend>
          <v-icon :icon="workspaces.find(item => item.id === activeId)?.personal ? 'mdi-account-outline' : 'mdi-domain'" color="primary" />
        </template>
        {{ workspaces.find(item => item.id === activeId)?.title }}
      </UiKitButton>
    </template>
    <v-card class="ui-kit-selection-menu ui-kit-workspace-switcher-menu mt-1" elevation="8">
      <v-list density="compact" class="ui-type-menu">
        <v-list-subheader class="ui-type-card-title text-h">{{ t('workspace.yourWorkspaces') }}</v-list-subheader>
        <v-list-item
          v-for="workspace in workspaces"
          :key="workspace.id"
          :disabled="switching"
          :active="workspace.id === activeId"
          color="primary"
          :title="workspace.title"
          :prepend-icon="workspace.personal ? 'mdi-account-outline' : 'mdi-domain'"
          @click="emit('select', workspace.id)"
        >
          <template #append><v-icon v-if="workspace.id === activeId" icon="mdi-check" color="primary" size="18" /></template>
        </v-list-item>
        <v-divider color="border" class="my-1 opacity-100" />
        <div class="px-2 pb-2 pt-1">
          <UiKitButton block kind="primary" prepend-icon="mdi-plus" @click="emit('create')">
            {{ t('workspace.newWorkspace') }}
          </UiKitButton>
        </div>
      </v-list>
    </v-card>
  </v-menu>
</template>
