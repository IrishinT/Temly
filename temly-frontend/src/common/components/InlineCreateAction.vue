<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'

const props = defineProps<{
  editing: boolean
  placeholder: string
  addLabel: string
  saveLabel: string
  cancelLabel: string
  disabled?: boolean
  maxLength?: number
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

function updateValue(event: Event) {
  const field = event.target as HTMLInputElement
  value.value = props.maxLength === undefined ? field.value : field.value.slice(0, props.maxLength)
  field.value = value.value
}

function handleFocusOut(event: FocusEvent) {
  const nextTarget = event.relatedTarget
  if (nextTarget instanceof Node && (event.currentTarget as HTMLElement).contains(nextTarget)) return
  if (!value.value.trim()) emit('cancel')
}
</script>

<template>
  <div :class="['inline-create', editing && 'is-editing', `inline-create--${appearance ?? 'neutral'}`]">
    <Transition name="inline-inner" mode="out-in" @after-enter="focusInputAfterEnter">
      <button v-if="!editing" key="trigger" type="button" class="inline-create-trigger" :disabled="disabled" @click="emit('start')">
        <v-icon icon="mdi-plus" size="20" />
        <span>{{ addLabel }}</span>
      </button>
      <form v-else key="form" class="inline-create-form" @submit.prevent="save" @focusout="handleFocusOut">
        <input ref="input" :value="value" type="text" class="inline-create-input" :placeholder="placeholder" :maxlength="maxLength" :disabled="disabled" @input="updateValue" @keydown.esc.prevent="emit('cancel')" />
        <div class="inline-create-actions">
          <v-tooltip :text="saveLabel">
            <template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" type="submit" icon="mdi-check" variant="text" class="button--ghost button--compact inline-create-save" :disabled="disabled || !value.trim()" :aria-label="saveLabel" /></template>
          </v-tooltip>
          <v-tooltip :text="cancelLabel">
            <template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" type="button" icon="mdi-close" variant="text" class="button--ghost button--compact inline-create-cancel" :disabled="disabled" :aria-label="cancelLabel" @click="emit('cancel')" /></template>
          </v-tooltip>
        </div>
      </form>
    </Transition>
  </div>
</template>

<style scoped>
.inline-create {
  position: relative;
  display: flex;
  width: 100%;
  min-height: 40px;
  overflow: hidden;
  border: 1px solid var(--outlined-border);
  border-radius: var(--radius-control);
  background: transparent;
  transition: border-color var(--motion-standard) ease, background-color var(--motion-standard) ease;
}
.inline-create:hover { border-color: var(--outlined-hover-border); background-color: var(--primary-hover-overlay); }
.inline-create:focus-within { border-color: var(--primary); box-shadow: 0 0 0 2px color-mix(in srgb, var(--primary) 24%, transparent); }
.inline-create-trigger,
.inline-create-form { display: flex; width: 100%; min-width: 0; min-height: 40px; align-items: center; margin: 0; border: 0; border-radius: inherit; background: transparent; }
.inline-create-trigger { justify-content: center; gap: var(--space-2); padding: 0 var(--space-3); color: var(--secondary-text); font: 500 var(--type-control-size)/1.4 var(--v-font-body); letter-spacing: 0.015em; cursor: pointer; transition: color var(--motion-standard) ease; }
.inline-create-trigger:hover { color: var(--primary); }
.inline-create-trigger:active { color: var(--primary-pressed); }
.inline-create-trigger:disabled { color: var(--outlined-disabled-text); cursor: default; }
.inline-create--accent { border-color: color-mix(in srgb, var(--primary) 52%, var(--control-border)); background: color-mix(in srgb, var(--primary) 9%, var(--surface)); }
.inline-create--accent .inline-create-trigger { color: var(--text-primary); font-size: var(--type-card-size); font-weight: 500; }
.inline-create--accent .inline-create-trigger .v-icon { color: var(--primary); }
.inline-create--accent:hover { border-color: color-mix(in srgb, var(--primary) 68%, var(--control-border)); background: color-mix(in srgb, var(--primary) 14%, var(--surface)); }
.inline-create-trigger .v-icon { transition: transform var(--motion-standard) ease; }
.inline-create-trigger:hover .v-icon { transform: scale(1.06); }
.inline-create-form { display: grid; grid-template-columns: minmax(0, 1fr) 80px; gap: var(--space-1); padding: 1px 4px 1px var(--space-3); }
.inline-create-input { width: 100%; min-width: 0; height: 36px; border: 0; outline: 0; background: transparent; color: var(--text-primary); font: 400 var(--type-control-size)/1.4 var(--v-font-body); }
.inline-create-input::placeholder { color: var(--placeholder); opacity: 1; }
.inline-create-actions { display: flex; align-items: center; gap: var(--space-1); }
.inline-create-form :deep(.v-btn.button--compact) { width: 36px; min-width: 36px; height: 36px; min-height: 36px; padding: 0; border-radius: var(--radius-control); }
.inline-create-save { color: var(--semantic-success) !important; }
.inline-create-save:hover:not(.v-btn--disabled) { background: color-mix(in srgb, var(--semantic-success) 14%, transparent) !important; }
.inline-create-cancel { color: var(--text-secondary) !important; }
.inline-create-cancel:hover:not(.v-btn--disabled) { background: var(--primary-hover-overlay) !important; }
.inline-inner-enter-active,
.inline-inner-leave-active { transition: opacity var(--motion-standard) ease, transform var(--motion-standard) ease; }
.inline-inner-enter-from,
.inline-inner-leave-to { opacity: 0; transform: translateY(2px); }
</style>
