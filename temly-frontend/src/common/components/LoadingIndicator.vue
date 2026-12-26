<script setup lang="ts">
withDefaults(defineProps<{ size?: number }>(), { size: 24 })
</script>

<template>
  <div class="loading-indicator" role="status">
    <v-progress-circular indeterminate :size="size" />
    <span v-if="$slots.default"><slot /></span>
  </div>
</template>

<style scoped>
.loading-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--ui-kit-space-3, 12px);
}
</style>
