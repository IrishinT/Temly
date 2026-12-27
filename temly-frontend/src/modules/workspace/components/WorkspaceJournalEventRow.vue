<script setup lang="ts">
defineProps<{
  eventTone: 'timeEntries' | 'projects' | 'clients' | 'members' | 'settings'
  eventIcon: string
  title: string
  details: { text: string; icon?: string; label?: string }[]
  changes: { field: string; from: string | null; to: string | null }[]
  actor: string
  displayedDate: string
  datetime?: string
}>()
</script>

<template>
  <tr>
    <td>
      <div class="journal-event">
        <span :class="['journal-event-icon', `journal-event-icon--${eventTone}`]" aria-hidden="true"><v-icon :icon="eventIcon" size="19" /></span>
        <div class="journal-event-body">
          <div class="journal-event-title">{{ title }}</div>
          <div v-for="(line, index) in details" :key="index" class="journal-event-detail">
            <v-tooltip v-if="line.icon && line.label" :text="line.label" content-class="edited-tooltip">
              <template #activator="{ props }"><v-icon v-bind="props" :icon="line.icon" size="15" aria-hidden="true" /></template>
            </v-tooltip>
            <v-icon v-else-if="line.icon" :icon="line.icon" size="15" aria-hidden="true" />
            <span>{{ line.text }}</span>
          </div>
          <dl v-if="changes.length" class="journal-changes">
            <div v-for="change in changes" :key="change.field" class="journal-change">
              <dt>{{ change.field }}:</dt>
              <dd class="journal-change-values">
                <span v-if="change.from !== null" class="journal-change-old"><del>{{ change.from }}</del></span>
                <span v-if="change.to !== null" class="journal-change-new">{{ change.to }}</span>
              </dd>
            </div>
          </dl>
        </div>
      </div>
    </td>
    <td class="journal-author">{{ actor }}</td>
    <td class="journal-date"><time :datetime="datetime">{{ displayedDate }}</time></td>
  </tr>
</template>

<style scoped>
.journal-event { display: flex; align-items: flex-start; gap: var(--space-3); }
.journal-event-icon { display: grid; width: var(--journal-event-icon-size); height: var(--journal-event-icon-size); flex: 0 0 var(--journal-event-icon-size); place-items: center; border-radius: var(--radius-demo-panel); }
.journal-event-icon--timeEntries { color: var(--primary); background: color-mix(in srgb, var(--primary) 14%, transparent); }
.journal-event-icon--projects, .journal-event-icon--clients { color: var(--semantic-success); background: color-mix(in srgb, var(--semantic-success) 14%, transparent); }
.journal-event-icon--members { color: var(--semantic-warning); background: color-mix(in srgb, var(--semantic-warning) 14%, transparent); }
.journal-event-icon--settings { color: var(--text-secondary); background: color-mix(in srgb, var(--text-secondary) 12%, transparent); }
.journal-event-title { color: var(--text-primary); font-size: var(--type-body-size); font-weight: 600; }
.journal-event-detail, .journal-author, .journal-date { color: var(--text-secondary); }
.journal-event-detail { display: flex; align-items: center; gap: var(--space-1-5); margin-top: var(--space-micro); }
.journal-event-body { flex: 1; min-width: 0; }
.journal-changes { display: grid; gap: var(--space-1); margin: var(--space-1-5) 0 0; }
.journal-change { display: flex; align-items: baseline; flex-wrap: wrap; gap: var(--space-tight) var(--space-1); min-width: 0; font-size: var(--type-secondary-size); }
.journal-change dt { font-weight: 600; }
.journal-change-values { display: flex; flex-wrap: wrap; gap: var(--space-tight) var(--space-2); margin: 0; }
.journal-change-old { color: var(--text-secondary); opacity: 0.72; }
.journal-change-new, .journal-change-old { min-width: 0; overflow-wrap: anywhere; }
.journal-date { font-variant-numeric: tabular-nums; }
</style>
