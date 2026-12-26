<script setup lang="ts">
import type { JournalDemoEvent } from '../workspaceUiKitTypes'

defineProps<{
  event: JournalDemoEvent
  title: string
  displayedDate: string
}>()
</script>

<template>
  <tr>
    <td>
      <div class="d-flex align-start ga-3">
        <span :class="['journal-demo-icon', `journal-demo-icon--${event.group}`]"><v-icon :icon="event.icon" size="18" /></span>
        <div class="journal-demo-event">
          <div class="font-weight-semibold">{{ title }}</div>
          <div v-if="event.subject" class="text-body-2 font-weight-medium">{{ event.subject }}</div>
          <div v-for="detail in event.details" :key="detail.label + detail.text" class="journal-demo-detail text-body-2 text-medium-emphasis">
            <v-tooltip :text="detail.label">
              <template #activator="{ props }"><v-icon v-bind="props" :icon="detail.icon" size="16" aria-hidden="true" /></template>
            </v-tooltip>
            <span>{{ detail.text }}</span>
          </div>
          <div v-for="change in event.changes ?? []" :key="change.field" class="journal-demo-change text-body-2">
            <span class="font-weight-medium">{{ change.field }}:</span>
            <del class="text-medium-emphasis">{{ change.from }}</del>
            <span>{{ change.to }}</span>
          </div>
        </div>
      </div>
    </td>
    <td class="text-body-2">{{ event.actor }}</td>
    <td class="text-body-2 text-no-wrap">{{ displayedDate }}</td>
  </tr>
</template>
