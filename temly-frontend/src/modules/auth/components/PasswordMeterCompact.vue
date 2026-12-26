<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { PasswordStrength } from '../composables/usePasswordStrength'

const props = defineProps<{
  strength: PasswordStrength
  score: number
  uiKitDemo?: boolean
}>()

const { t } = useI18n()

const strengthColor = computed(() => {
  if (props.uiKitDemo) {
    switch (props.strength) {
      case 'weak': return 'var(--ui-kit-semantic-danger)'
      case 'medium': return 'var(--ui-kit-semantic-warning)'
      case 'strong': return 'var(--ui-kit-semantic-success)'
      default: return 'var(--ui-kit-text-secondary)'
    }
  }

  switch (props.strength) {
    case 'weak': return '#ef4444'
    case 'medium': return '#f59e0b'
    case 'strong': return '#22c55e'
    default: return 'rgba(255, 255, 255, 0.12)'
  }
})

const trackColor = computed(() => props.uiKitDemo ? 'var(--ui-kit-primary-hover-overlay)' : 'rgba(255, 255, 255, 0.12)')

const strengthLabel = computed(() => {
  switch (props.strength) {
    case 'weak': return t('auth.strengthWeak')
    case 'medium': return t('auth.strengthMedium')
    case 'strong': return t('auth.strengthStrong')
    default: return ''
  }
})
</script>

<template>
  <div v-if="strength !== 'empty'" class="password-meter-compact mt-2">
    <div class="meter-segments d-flex ga-1 mb-1">
      <div
        v-for="idx in 3"
        :key="idx"
        class="meter-segment flex-1-1"
        :style="{
          backgroundColor: idx <= score && strength !== 'weak'
            ? strengthColor
            : idx === 1 && strength === 'weak'
              ? strengthColor
              : trackColor
        }"
      ></div>
    </div>
    <div class="d-flex justify-space-between align-center">
      <span class="text-caption text-medium-emphasis">{{ t('auth.strengthLabel') }}</span>
      <span class="text-caption font-weight-bold" :style="{ color: strengthColor }">
        {{ strengthLabel }}
      </span>
    </div>
  </div>
</template>

<style scoped>
.password-meter-compact {
  width: 100%;
}

.meter-segments {
  height: 4px;
}

.meter-segment {
  height: 100%;
  border-radius: 2px;
  transition: background-color 0.25s ease;
}
</style>
