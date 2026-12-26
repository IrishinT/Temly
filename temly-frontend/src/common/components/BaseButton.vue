<script setup lang="ts">
import { computed, useAttrs } from 'vue'
import { VBtn } from 'vuetify/components'
import { getBaseButtonPreset, type BaseButtonKind, type ButtonSemantic } from './buttonPresets'
type Intent = 'cancel' | 'confirm'

const props = withDefaults(defineProps<{
  kind?: BaseButtonKind
  semantic?: ButtonSemantic
  intent?: Intent
  compact?: boolean
}>(), { kind: 'primary', compact: false })

defineOptions({ inheritAttrs: false })

const attrs = useAttrs()
const preset = computed(() => getBaseButtonPreset(props.kind, props.semantic))
const classes = computed(() => [
  'text-none',
  preset.value.classes,
  props.intent === 'cancel' && 'dialog-action--cancel',
  props.intent === 'confirm' && 'dialog-action--confirm',
  props.compact && 'button--compact'
])
</script>

<template>
  <component :is="VBtn" v-bind="attrs" :variant="preset.vuetifyVariant" :class="classes">
    <template v-for="(_, slotName) in $slots" :key="slotName" #[slotName]="slotProps">
      <slot :name="slotName" v-bind="slotProps ?? {}" />
    </template>
  </component>
</template>
