<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{
  fill?: 'dark' | 'light'
  typography?: 'control' | 'secondary' | 'caption' | 'menu'
  menuTypography?: 'control' | 'secondary' | 'caption' | 'menu'
}>(), { fill: 'dark' })

const typographyClass = computed(() => props.typography ? `ui-type-${props.typography}` : undefined)
const menuTypographyClass = computed(() => props.menuTypography ? `ui-type-${props.menuTypography}` : typographyClass.value)
const controlClass = computed(() => ['ui-kit-report-field', typographyClass.value].filter(Boolean).join(' '))
const selectionClass = computed(() => ['ui-kit-report-field', 'ui-kit-selection-field', typographyClass.value].filter(Boolean).join(' '))
const selectionMenuClass = computed(() => ['ui-kit-selection-menu', menuTypographyClass.value].filter(Boolean).join(' '))
const defaults = computed(() => ({
  VTextField: { class: controlClass.value, variant: 'outlined', density: 'compact' },
  VTextarea: { class: controlClass.value, variant: 'outlined', density: 'compact' },
  VSelect: {
    class: selectionClass.value,
    variant: 'outlined',
    density: 'compact',
    menuProps: { contentClass: selectionMenuClass.value }
  },
  VAutocomplete: {
    class: selectionClass.value,
    variant: 'outlined',
    density: 'compact',
    menuProps: { contentClass: selectionMenuClass.value }
  },
  VCombobox: {
    class: selectionClass.value,
    variant: 'outlined',
    density: 'compact',
    menuProps: { contentClass: selectionMenuClass.value }
  },
  VCheckbox: { class: typographyClass.value, color: 'primary' },
  VRadioGroup: { class: typographyClass.value, color: 'primary' },
  VSwitch: { class: typographyClass.value, color: 'primary' }
}))
</script>

<template>
  <v-defaults-provider :defaults="defaults">
    <div class="ui-kit-form-controls" :style="{ '--ui-kit-field-fill': `var(--ui-kit-field-fill-${props.fill ?? 'dark'})` }">
      <slot />
    </div>
  </v-defaults-provider>
</template>
