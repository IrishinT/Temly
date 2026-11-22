<script setup lang="ts">
// Общая заглушка для пустых разделов: иконка, заголовок и подпись в одном стиле
defineProps<{
  title: string
  subtitle?: string
  icon?: string
  minHeight?: string
}>()
</script>

<template>
  <v-card
    class="empty-state pa-10 border rounded-xl bg-surface text-center d-flex flex-column align-center justify-center"
    elevation="0"
    :style="minHeight ? { minHeight } : undefined"
  >
    <v-icon :icon="icon ?? 'mdi-file-chart-outline'" size="48" class="text-medium-emphasis mb-3 opacity-50" />
    <p class="text-h6 font-weight-bold mb-1">{{ title }}</p>
    <p v-if="subtitle" class="text-body-2 text-medium-emphasis mb-0">{{ subtitle }}</p>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; border-color: var(--border) !important; }
</style>
