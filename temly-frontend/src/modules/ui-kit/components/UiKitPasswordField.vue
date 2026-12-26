<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import UiKitButton from '@/common/components/UiKitButton.vue'

defineOptions({ inheritAttrs: false })

const props = withDefaults(defineProps<{
  modelValue: string
  visible?: boolean
  invalid?: boolean
  errorMessages?: string[]
  disabled?: boolean
  readonly?: boolean
}>(), { visible: undefined, invalid: false, errorMessages: () => [] })

const emit = defineEmits<{
  'update:modelValue': [value: string]
  'update:visible': [value: boolean]
}>()

const { t } = useI18n()
const ownVisible = ref(false)
const isVisible = computed(() => props.visible ?? ownVisible.value)

function toggleVisibility() {
  const next = !isVisible.value
  ownVisible.value = next
  emit('update:visible', next)
}

</script>

<template>
  <v-text-field
    v-bind="$attrs"
    :model-value="modelValue"
    :type="isVisible ? 'text' : 'password'"
    :disabled="disabled"
    :readonly="readonly"
    :error="invalid"
    :error-messages="invalid ? errorMessages : []"
    @update:model-value="emit('update:modelValue', String($event ?? ''))"
  >
    <template #append-inner>
      <UiKitButton
        kind="ghost"
        type="button"
        size="small"
        :icon="isVisible ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
        :aria-label="isVisible ? t('auth.hidePassword') : t('auth.showPassword')"
        :aria-pressed="isVisible"
        :disabled="disabled"
        @click.stop="toggleVisibility"
      />
    </template>
  </v-text-field>
</template>
