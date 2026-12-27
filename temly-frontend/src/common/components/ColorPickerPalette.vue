<script setup lang="ts">
import type { PaletteColor } from '@/common/types/colors'
import { ENTITY_PALETTE } from '@/common/ui/entityPalette'
import { useEntityColor } from '@/common/composables/useEntityColor'

defineProps<{
  modelValue: PaletteColor
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: PaletteColor): void
}>()

const colors = Object.keys(ENTITY_PALETTE) as PaletteColor[]
const getEntityColor = useEntityColor()
</script>

<template>
  <div class="color-palette d-flex flex-wrap ga-2 py-1">
    <button
      v-for="colorKey in colors"
      :key="colorKey"
      type="button"
      class="color-circle"
      :style="{ backgroundColor: getEntityColor(colorKey) }"
      :class="{ 'is-selected': modelValue === colorKey }"
      @click="emit('update:modelValue', colorKey)"
    >
      <v-icon
        v-if="modelValue === colorKey"
        icon="mdi-check"
        size="16"
        color="white"
      />
    </button>
  </div>
</template>

<style scoped>
.color-circle {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid transparent;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.15s ease, border-color 0.15s ease;
  outline: none;
}

.color-circle:hover {
  transform: scale(1.15);
}

.color-circle.is-selected {
  border-color: #ffffff;
  transform: scale(1.1);
  box-shadow: 0 0 8px rgba(0, 0, 0, 0.5);
}
</style>
