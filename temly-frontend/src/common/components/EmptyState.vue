<script setup lang="ts">
// Общая заглушка для пустых разделов: иконка, заголовок и подпись в одном стиле
const props = defineProps<{
  title: string
  subtitle?: string
  icon?: string
  minHeight?: string
  bare?: boolean
  size?: 'default' | 'section'
}>()
</script>

<template>
  <v-card
    :class="['empty-state pa-10 text-center d-flex flex-column align-center justify-center', props.bare ? 'empty-state--bare' : 'border rounded-xl bg-surface', props.size === 'section' && 'empty-state--section']"
    elevation="0"
    :style="minHeight ? { minHeight } : undefined"
  >
    <v-icon :icon="icon ?? 'mdi-file-chart-outline'" size="48" class="text-medium-emphasis mb-3 opacity-50" />
    <p class="text-h6 font-weight-bold mb-1">{{ title }}</p>
    <p v-if="subtitle" class="text-body-2 text-medium-emphasis mb-0">{{ subtitle }}</p>
    <div v-if="$slots.actions" class="empty-state__actions"><slot name="actions" /></div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--surface) !important; border-color: var(--border) !important; }
.empty-state--bare { background: transparent !important; border: 0 !important; border-radius: 0 !important; box-shadow: none !important; }
.empty-state--section { min-height: 270px; padding: var(--space-4) !important; border-radius: var(--radius-card) !important; }
.empty-state--section > .v-icon { display: grid; width: 72px; height: 72px; place-items: center; background: transparent; color: var(--primary) !important; font-size: 68px !important; margin: 0 0 26px !important; opacity: 1 !important; }
.empty-state--section > .text-h6 { color: var(--text-primary); font-size: var(--type-section-size); font-weight: 650; margin: 0 0 4px !important; }
.empty-state--section > .text-body-2 { color: var(--text-secondary); font-size: var(--type-card-size); margin: 0 !important; }
.empty-state__actions { display: flex; justify-content: center; margin-top: var(--space-3); }
</style>
