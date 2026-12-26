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
