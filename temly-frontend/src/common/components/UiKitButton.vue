<script setup lang="ts">
import { computed, useAttrs } from 'vue'
import { VBtn } from 'vuetify/components'
import { getUiKitButtonPreset, type UiKitButtonKind, type UiKitSemantic } from './uiKitButtonPreset'
type Intent = 'cancel' | 'confirm'

const props = withDefaults(defineProps<{
  kind?: UiKitButtonKind
  semantic?: UiKitSemantic
  intent?: Intent
  compact?: boolean
}>(), { kind: 'primary', compact: false })

defineOptions({ inheritAttrs: false })

const attrs = useAttrs()
const preset = computed(() => getUiKitButtonPreset(props.kind, props.semantic))
const classes = computed(() => [
  'text-none',
  preset.value.classes,
  props.intent === 'cancel' && 'ui-kit-confirm-cancel',
  props.intent === 'confirm' && 'ui-kit-confirm-action',
  props.compact && 'ui-kit-compact-action'
])
</script>

<template>
  <component :is="VBtn" v-bind="attrs" :variant="preset.vuetifyVariant" :class="classes">
    <template v-for="(_, slotName) in $slots" :key="slotName" #[slotName]="slotProps">
      <slot :name="slotName" v-bind="slotProps ?? {}" />
    </template>
  </component>
</template>
