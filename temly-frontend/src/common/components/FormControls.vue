<script setup lang="ts">
import { computed } from 'vue'
import { FORM_CONTROL_DEFAULTS } from './formControlDefaults'

const props = withDefaults(defineProps<{
  fill?: 'dark' | 'light'
  typography?: 'control' | 'secondary' | 'caption' | 'menu'
  menuTypography?: 'control' | 'secondary' | 'caption' | 'menu'
}>(), { fill: 'dark' })

const typographyClass = computed(() => props.typography ? `ui-type-${props.typography}` : undefined)
const menuTypographyClass = computed(() => props.menuTypography ? `ui-type-${props.menuTypography}` : typographyClass.value)
const controlClass = computed(() => ['form-field', typographyClass.value].filter(Boolean).join(' '))
const selectionClass = computed(() => ['form-field', 'form-select', typographyClass.value].filter(Boolean).join(' '))
const selectionMenuClass = computed(() => ['selection-menu', menuTypographyClass.value].filter(Boolean).join(' '))
const defaults = computed(() => ({
  ...FORM_CONTROL_DEFAULTS,
  VTextField: { ...FORM_CONTROL_DEFAULTS.VTextField, class: controlClass.value },
  VTextarea: { ...FORM_CONTROL_DEFAULTS.VTextarea, class: controlClass.value },
  VSelect: {
    ...FORM_CONTROL_DEFAULTS.VSelect,
    class: selectionClass.value,
    menuProps: { ...FORM_CONTROL_DEFAULTS.VSelect.menuProps, contentClass: selectionMenuClass.value }
  },
  VAutocomplete: {
    ...FORM_CONTROL_DEFAULTS.VAutocomplete,
    class: selectionClass.value,
    menuProps: { ...FORM_CONTROL_DEFAULTS.VAutocomplete.menuProps, contentClass: selectionMenuClass.value }
  },
  VCombobox: {
    ...FORM_CONTROL_DEFAULTS.VCombobox,
    class: selectionClass.value,
    menuProps: { ...FORM_CONTROL_DEFAULTS.VCombobox.menuProps, contentClass: selectionMenuClass.value }
  },
  VCheckbox: { ...FORM_CONTROL_DEFAULTS.VCheckbox, class: typographyClass.value },
  VRadioGroup: { ...FORM_CONTROL_DEFAULTS.VRadioGroup, class: typographyClass.value },
  VSwitch: { ...FORM_CONTROL_DEFAULTS.VSwitch, class: typographyClass.value }
}))
</script>

<template>
  <v-defaults-provider :defaults="defaults">
    <div class="form-controls" :style="{ '--field-fill': `var(--field-fill-${props.fill ?? 'dark'})` }">
      <slot />
    </div>
  </v-defaults-provider>
</template>
