<script setup lang="ts">
// Общая заглушка для пустых разделов: иконка, заголовок и подпись в одном стиле
const props = defineProps<{
  title: string
  subtitle?: string
  icon?: string
  minHeight?: string
  bare?: boolean
}>()
</script>

<template>
  <v-card
    :class="['empty-state pa-10 text-center d-flex flex-column align-center justify-center', props.bare ? 'empty-state--bare' : 'border rounded-xl bg-surface']"
    elevation="0"
    :style="minHeight ? { minHeight } : undefined"
  >
    <v-icon :icon="icon ?? 'mdi-file-chart-outline'" size="48" class="text-medium-emphasis mb-3 opacity-50" />
    <p class="text-h6 font-weight-bold mb-1">{{ title }}</p>
    <p v-if="subtitle" class="text-body-2 text-medium-emphasis mb-0">{{ subtitle }}</p>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; }
.empty-state--bare { background: transparent !important; border: 0 !important; border-radius: 0 !important; box-shadow: none !important; }
</style>
