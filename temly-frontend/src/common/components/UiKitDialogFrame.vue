<script setup lang="ts">
withDefaults(defineProps<{
  uiKit?: boolean
  variant?: 'form' | 'confirmation' | 'warning' | 'danger'
  headerClass?: string
  contentClass?: string
  actionsClass?: string
}>(), { uiKit: true, variant: 'form' })

defineOptions({ inheritAttrs: false })

const formControlDefaults = {
  VTextField: { class: 'ui-kit-report-field', variant: 'outlined', density: 'compact' },
  VTextarea: { class: 'ui-kit-report-field', variant: 'outlined', density: 'compact' },
  VSelect: {
    class: 'ui-kit-report-field ui-kit-selection-field',
    variant: 'outlined',
    density: 'compact',
    menuProps: { contentClass: 'ui-kit-selection-menu' }
  },
  VAutocomplete: {
    class: 'ui-kit-report-field ui-kit-selection-field',
    variant: 'outlined',
    density: 'compact',
    menuProps: { contentClass: 'ui-kit-selection-menu' }
  },
  VCombobox: {
    class: 'ui-kit-report-field ui-kit-selection-field',
    variant: 'outlined',
    density: 'compact',
    menuProps: { contentClass: 'ui-kit-selection-menu' }
  },
  VCheckbox: { color: 'primary' },
  VRadioGroup: { color: 'primary' },
  VSwitch: { color: 'primary' }
}
</script>

<template>
  <v-card
    v-bind="$attrs"
    :class="uiKit && ['ui-kit-dialog-frame', `ui-kit-dialog-frame--${variant}`]"
  >
    <v-defaults-provider :defaults="formControlDefaults" :disabled="!uiKit">
      <template v-if="$slots.header || $slots.content || $slots.actions">
        <v-card-title v-if="$slots.header" :class="headerClass"><slot name="header" /></v-card-title>
        <v-card-text v-if="$slots.content" :class="contentClass"><slot name="content" /></v-card-text>
        <v-card-actions v-if="$slots.actions" :class="actionsClass"><slot name="actions" /></v-card-actions>
      </template>
      <slot v-else />
    </v-defaults-provider>
  </v-card>
</template>
