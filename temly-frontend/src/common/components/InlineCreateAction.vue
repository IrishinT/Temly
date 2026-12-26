<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'

const props = defineProps<{
  editing: boolean
  placeholder: string
  addLabel: string
  saveLabel: string
  cancelLabel: string
  disabled?: boolean
  appearance?: 'neutral' | 'accent'
}>()

const emit = defineEmits<{
  (event: 'start'): void
  (event: 'save', value: string): void
  (event: 'cancel'): void
}>()

const input = ref<HTMLInputElement | null>(null)
const value = ref('')

watch(() => props.editing, async editing => {
  if (!editing) {
    value.value = ''
  }
})

async function focusInputAfterEnter() {
  if (!props.editing) return
  await nextTick()
  requestAnimationFrame(() => {
    if (props.editing) input.value?.focus()
  })
}

function save() {
  const name = value.value.trim()
  if (name && !props.disabled) emit('save', name)
}

function handleFocusOut(event: FocusEvent) {
  const nextTarget = event.relatedTarget
  if (nextTarget instanceof Node && (event.currentTarget as HTMLElement).contains(nextTarget)) return
  if (!value.value.trim()) emit('cancel')
}
</script>

<template>
  <div :class="['ui-kit-inline-create', editing && 'is-editing', `ui-kit-inline-create--${appearance ?? 'neutral'}`]">
    <Transition name="ui-kit-inline-inner" mode="out-in" @after-enter="focusInputAfterEnter">
      <button v-if="!editing" key="trigger" type="button" class="ui-kit-inline-create-trigger" :disabled="disabled" @click="emit('start')">
        <v-icon icon="mdi-plus" size="20" />
        <span>{{ addLabel }}</span>
      </button>
      <form v-else key="form" class="ui-kit-inline-create-form" @submit.prevent="save" @focusout="handleFocusOut">
        <input ref="input" v-model="value" type="text" class="ui-kit-inline-create-input" :placeholder="placeholder" :disabled="disabled" @keydown.esc.prevent="emit('cancel')" />
        <div class="ui-kit-inline-create-actions">
          <v-btn type="submit" icon="mdi-check" variant="text" class="ui-kit-ghost-action ui-kit-compact-action ui-kit-inline-create-save" :disabled="disabled || !value.trim()" :aria-label="saveLabel" />
          <v-btn type="button" icon="mdi-close" variant="text" class="ui-kit-ghost-action ui-kit-compact-action ui-kit-inline-create-cancel" :disabled="disabled" :aria-label="cancelLabel" @click="emit('cancel')" />
        </div>
      </form>
    </Transition>
  </div>
</template>
