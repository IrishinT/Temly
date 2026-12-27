<script setup lang="ts">
import { useI18n } from 'vue-i18n'

withDefaults(defineProps<{ rows?: number }>(), { rows: 4 })

const { t } = useI18n()
</script>

<template>
  <v-card variant="flat" class="border rounded-xl bg-surface overflow-hidden">
    <v-table class="workspace-members-skeleton">
      <thead>
        <tr>
          <th>{{ t('team.tableUser') }}</th>
          <th>{{ t('team.tableEmail') }}</th>
          <th>{{ t('team.tableRole') }}</th>
          <th>{{ t('team.tableJoinedAt') }}</th>
          <th><span class="d-sr-only">{{ t('team.removeMemberTooltip') }}</span></th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row">
          <td><div class="workspace-member-skeleton-identity"><v-skeleton-loader type="avatar" class="workspace-member-skeleton-avatar" /><v-skeleton-loader type="text" class="workspace-member-skeleton-name" /></div></td>
          <td><v-skeleton-loader type="text" class="workspace-member-skeleton-email" /></td>
          <td><v-skeleton-loader type="button" class="workspace-member-skeleton-role" /></td>
          <td><v-skeleton-loader type="text" class="workspace-member-skeleton-date" /></td>
          <td class="text-right"><v-skeleton-loader type="avatar" class="workspace-member-skeleton-action" /></td>
        </tr>
      </tbody>
    </v-table>
  </v-card>
</template>

<style scoped>
.workspace-members-skeleton { overflow: hidden; background: transparent; }
.workspace-members-skeleton :deep(.v-table__wrapper > table) { min-width: 760px; table-layout: fixed; }
.workspace-members-skeleton :deep(th) { height: 48px; border-bottom: 1px solid var(--border); color: var(--text-secondary); font-size: var(--type-caption-size); font-weight: 600; text-align: left; }
.workspace-members-skeleton :deep(th:first-child) { width: 28%; }
.workspace-members-skeleton :deep(th:nth-child(2)) { width: 24%; }
.workspace-members-skeleton :deep(th:nth-child(3)) { width: 18%; }
.workspace-members-skeleton :deep(th:nth-child(4)) { width: 20%; }
.workspace-members-skeleton :deep(th:last-child) { width: 72px; }
.workspace-members-skeleton :deep(td) { height: 64px; border-bottom: 1px solid color-mix(in srgb, var(--border) 72%, transparent); }
.workspace-members-skeleton :deep(tbody tr:last-child td) { border-bottom: 0; }
.workspace-members-skeleton :deep(.v-skeleton-loader) { min-width: 0; background: transparent; }
.workspace-members-skeleton :deep(.v-skeleton-loader__avatar),
.workspace-members-skeleton :deep(.v-skeleton-loader__button),
.workspace-members-skeleton :deep(.v-skeleton-loader__text) { background: color-mix(in srgb, var(--control-border) 32%, var(--surface-elevated)); }
.workspace-members-skeleton :deep(.v-skeleton-loader__bone::after) { background: linear-gradient(90deg, transparent, color-mix(in srgb, var(--text-secondary) 9%, transparent), transparent); animation-duration: 1.8s; }
.workspace-member-skeleton-identity { display: flex; align-items: center; gap: var(--space-3); }
.workspace-members-skeleton :deep(.workspace-member-skeleton-avatar) { width: 36px; height: 36px; flex: 0 0 36px; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-avatar .v-skeleton-loader__avatar) { width: 36px; height: 36px; margin: 0; border-radius: 50%; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-name) { width: 132px; height: 14px; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-email) { width: min(100%, 164px); height: 14px; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-role) { width: min(100%, 150px); height: 40px; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-role .v-skeleton-loader__button) { width: 100%; max-width: none; height: 40px; margin: 0; border: 1px solid var(--control-border); border-radius: var(--radius-control); }
.workspace-members-skeleton :deep(.workspace-member-skeleton-date) { width: 104px; height: 14px; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-action) { width: 36px; height: 36px; margin-left: auto; }
.workspace-members-skeleton :deep(.workspace-member-skeleton-action .v-skeleton-loader__avatar) { width: 20px; height: 20px; margin: 8px; border-radius: 50%; }
</style>
