<script setup lang="ts">
withDefaults(defineProps<{
  layout?: 'confirmation' | 'form' | 'custom'
}>(), { layout: 'confirmation' })

defineOptions({ inheritAttrs: false })
</script>

<template>
  <div v-bind="$attrs" :class="['ui-kit-dialog-actions', `ui-kit-dialog-actions--${layout}`]">
    <slot name="cancel" />
    <slot />
    <slot name="confirm" />
  </div>
</template>
