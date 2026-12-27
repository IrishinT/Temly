<script setup lang="ts">
defineProps<{
  icon: string
  tone: 'info' | 'success' | 'warning' | 'error'
}>()
</script>

<template>
  <div :class="['ui-kit-auth-confirmation-icon', `ui-kit-auth-confirmation-icon--${tone}`]">
    <v-icon :icon="icon" size="34" />
  </div>
</template>

<style scoped>
.ui-kit-auth-confirmation-icon {
  display: grid;
  width: var(--auth-status-icon-box-size);
  height: var(--auth-status-icon-box-size);
  margin: 0 auto var(--space-4);
  place-items: center;
  border-radius: 50%;
}

.ui-kit-auth-confirmation-icon--info { color: var(--primary); background: color-mix(in srgb, var(--primary) 12%, var(--surface)); }
.ui-kit-auth-confirmation-icon--success { color: var(--semantic-success); background: color-mix(in srgb, var(--semantic-success) 12%, var(--surface)); }
.ui-kit-auth-confirmation-icon--warning { color: var(--semantic-warning); background: color-mix(in srgb, var(--semantic-warning) 12%, var(--surface)); }
.ui-kit-auth-confirmation-icon--error { color: var(--semantic-danger); background: color-mix(in srgb, var(--semantic-danger) 12%, var(--surface)); }
</style>
