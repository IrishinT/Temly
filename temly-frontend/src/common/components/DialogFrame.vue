<script setup lang="ts">
import { FORM_CONTROL_DEFAULTS } from './formControlDefaults'

withDefaults(defineProps<{
  uiKit?: boolean
  variant?: 'form' | 'confirmation' | 'warning' | 'danger'
  headerClass?: string
  contentClass?: string
  actionsClass?: string
}>(), { uiKit: true, variant: 'form' })

defineOptions({ inheritAttrs: false })

</script>

<template>
  <v-card
    v-bind="$attrs"
    :class="uiKit && ['dialog-frame', `dialog-frame--${variant}`]"
  >
    <v-defaults-provider :defaults="FORM_CONTROL_DEFAULTS" :disabled="!uiKit">
      <template v-if="$slots.header || $slots.content || $slots.actions">
        <v-card-title v-if="$slots.header" :class="headerClass"><slot name="header" /></v-card-title>
        <v-card-text v-if="$slots.content" :class="contentClass"><slot name="content" /></v-card-text>
        <v-card-actions v-if="$slots.actions" :class="actionsClass"><slot name="actions" /></v-card-actions>
      </template>
      <slot v-else />
    </v-defaults-provider>
  </v-card>
</template>
