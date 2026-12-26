<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'

// Атрибуты и обработчики (placeholder, autofocus, @blur, @keydown и т.д.) уходят на <input>
defineOptions({ inheritAttrs: false })

// Явный default undefined: без него Vue приводит отсутствующий булев проп к false,
// и внутреннее состояние (uncontrolled-режим) никогда не используется
const props = withDefaults(defineProps<{
  modelValue: string
  // Управляемая видимость: если передана, состояние хранит родитель (одна кнопка на форму)
  visible?: boolean
  invalid?: boolean
}>(), {
  visible: undefined
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'update:visible', value: boolean): void
}>()

const { t } = useI18n()

const inputRef = ref<HTMLInputElement | null>(null)
const ownVisible = ref(false)
const isVisible = computed(() => props.visible ?? ownVisible.value)

function toggle() {
  const next = !isVisible.value
  ownVisible.value = next
  emit('update:visible', next)
}

defineExpose({
  focus: () => inputRef.value?.focus()
})
</script>

<template>
  <div class="password-input">
    <input
      ref="inputRef"
      v-bind="$attrs"
      :value="modelValue"
      :type="isVisible ? 'text' : 'password'"
      class="custom-input"
      :class="{ 'is-invalid': invalid }"
      @input="emit('update:modelValue', ($event.target as HTMLInputElement).value)"
    />
    <v-btn
      :icon="isVisible ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
      :aria-label="isVisible ? t('auth.hidePassword') : t('auth.showPassword')"
      variant="text"
      size="small"
      class="password-toggle"
      @click="toggle"
    />
  </div>
</template>

<style scoped>
.password-input {
  position: relative;
  display: flex;
  align-items: center;
}

.custom-input {
  width: 100%;
  padding: 0.75rem 2.5rem 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
  transition: border-color 0.2s;
}

.custom-input:focus {
  border-color: var(--ui-kit-primary);
}

.custom-input.is-invalid {
  border-color: rgba(239, 68, 68, 0.5);
}

.custom-input.is-invalid:focus {
  border-color: #ef4444;
}

.password-toggle {
  position: absolute;
  right: 6px;
  color: var(--ui-kit-text-secondary);
}

.password-toggle:hover {
  color: var(--ui-kit-text-primary);
}
</style>
