<script setup lang="ts">
withDefaults(defineProps<{
  title: string
  description: string
  state: 'content' | 'loading' | 'empty' | 'error' | 'forbidden'
  eventHeading: string
  authorHeading: string
  dateHeading: string
}>(), { state: 'content' })
</script>

<template>
  <v-card class="workspace-journal-panel bg-surface rounded-xl border pa-5" elevation="0">
    <div class="workspace-journal-heading">
      <div>
        <h2 class="text-h6 font-weight-bold">{{ title }}</h2>
        <p class="text-body-2 text-medium-emphasis mb-0">{{ description }}</p>
      </div>
      <slot name="header-actions" />
    </div>

    <div v-if="state !== 'forbidden' && $slots.filters" class="workspace-journal-filter-row">
      <div class="workspace-journal-filters"><slot name="filters" /></div>
      <div v-if="$slots.filterActions" class="workspace-journal-filter-actions"><slot name="filterActions" /></div>
    </div>

    <div v-if="state !== 'content'" :class="['workspace-journal-state', `workspace-journal-state--${state}`]">
      <slot :name="state" />
    </div>
    <template v-else>
      <v-table class="workspace-journal-table ui-type-table">
        <colgroup>
          <col class="workspace-journal-event-column" />
          <col class="workspace-journal-author-column" />
          <col class="workspace-journal-date-column" />
        </colgroup>
        <thead>
          <tr>
            <th scope="col">{{ eventHeading }}</th>
            <th scope="col">{{ authorHeading }}</th>
            <th scope="col">{{ dateHeading }}</th>
          </tr>
        </thead>
        <tbody><slot name="rows" /></tbody>
      </v-table>
      <div v-if="$slots.pagination" class="workspace-journal-pagination">
        <div class="workspace-journal-page-status"><slot name="page-status" /></div>
        <slot name="pagination" />
        <div aria-hidden="true" />
      </div>
    </template>
  </v-card>
</template>

<style scoped>
.workspace-journal-heading { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); margin-bottom: var(--space-4); }
.workspace-journal-heading h2 { margin: 0 0 var(--space-2); }
.workspace-journal-filter-row { display: flex; align-items: center; gap: var(--space-3); margin-bottom: var(--space-4); }
.workspace-journal-filters { display: grid; flex: 1 1 0; min-width: 0; grid-template-columns: repeat(3, minmax(0, 1fr)); align-items: start; gap: var(--space-3); }
.workspace-journal-filters :deep(> *) { min-width: 0; align-self: start; }
.workspace-journal-filter-actions { flex: 0 0 auto; }
.workspace-journal-filter-actions:empty { display: none; }
.workspace-journal-state { display: flex; min-height: var(--journal-state-min-height); flex-direction: column; align-items: center; justify-content: center; gap: var(--space-4); }
.workspace-journal-table :deep(table) { table-layout: fixed; }
.workspace-journal-event-column { width: 52%; }
.workspace-journal-author-column { width: 23%; }
.workspace-journal-date-column { width: 25%; }
.workspace-journal-table :deep(th) { --v-table-header-height: 42px; color: var(--text-secondary); font-size: var(--type-secondary-size); font-weight: 600; }
.workspace-journal-table :deep(td) { padding-block: var(--space-2-5); overflow-wrap: anywhere; }
.workspace-journal-pagination { display: grid; min-height: 48px; grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr); align-items: center; margin-top: var(--space-3); }
.workspace-journal-page-status { color: var(--text-secondary); font-size: var(--type-caption-size); }
.workspace-journal-pagination :deep(.v-btn) { width: 36px; min-width: 36px; height: 36px; border-radius: var(--radius-control); background: transparent; color: var(--text-primary); font-family: var(--v-font-body); font-size: var(--type-control-size); font-weight: 500; box-shadow: none; transition: background-color var(--motion-standard) ease, color var(--motion-standard) ease, transform var(--motion-fast) ease; }
.workspace-journal-pagination :deep(.v-btn .v-btn__overlay), .workspace-journal-pagination :deep(.v-btn .v-btn__underlay) { opacity: 0; }
.workspace-journal-pagination :deep(.v-btn:hover:not(.v-btn--disabled, .v-btn--active)) { background: var(--primary-hover-overlay); color: var(--primary); }
.workspace-journal-pagination :deep(.v-btn:is(.v-btn--active, [aria-current="page"])), .workspace-journal-pagination :deep(.v-pagination__item--is-active > .v-btn) { background: var(--primary-button-fill) !important; color: var(--primary-button-text) !important; font-weight: 600; }
.workspace-journal-pagination :deep(.v-pagination__item--is-active .v-btn:hover) { background: var(--primary-button-hover); color: var(--primary-button-text); }
.workspace-journal-pagination :deep(.v-btn:focus-visible) { outline: 2px solid var(--primary-button-focus); outline-offset: 2px; }
.workspace-journal-pagination :deep(.v-btn:active:not(.v-btn--disabled)) { transform: scale(0.98); }
.workspace-journal-pagination :deep(.v-btn.v-btn--disabled) { background: transparent; color: var(--disabled-text); opacity: 1; }
.workspace-journal-state--error :deep(.empty-state > .v-icon) { color: var(--semantic-danger) !important; }

@media (max-width: 800px) {
  .workspace-journal-filters { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 520px) {
  .workspace-journal-heading { align-items: flex-start; flex-direction: column; }
  .workspace-journal-filters { grid-template-columns: 1fr; }
}
</style>
