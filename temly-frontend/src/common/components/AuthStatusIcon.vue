<script setup lang="ts">
defineProps<{
  icon: string
  tone: 'info' | 'success' | 'warning' | 'error'
}>()
</script>

<template>
  <div :class="['auth-status-icon', `auth-status-icon--${tone}`]">
    <v-icon :icon="icon" size="34" />
  </div>
</template>

<style scoped>
.auth-status-icon {
  display: grid;
  width: var(--auth-status-icon-box-size);
  height: var(--auth-status-icon-box-size);
  margin: 0 auto var(--space-4);
  place-items: center;
  border-radius: 50%;
}

.auth-status-icon--info { color: var(--primary); background: color-mix(in srgb, var(--primary) 12%, var(--surface)); }
.auth-status-icon--success { color: var(--semantic-success); background: color-mix(in srgb, var(--semantic-success) 12%, var(--surface)); }
.auth-status-icon--warning { color: var(--semantic-warning); background: color-mix(in srgb, var(--semantic-warning) 12%, var(--surface)); }
.auth-status-icon--error { color: var(--semantic-danger); background: color-mix(in srgb, var(--semantic-danger) 12%, var(--surface)); }
</style>
