<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import PasswordMeterCompact from './PasswordMeterCompact.vue'
import type { PasswordStrength } from '../composables/usePasswordStrength'

const props = defineProps<{
  progressPercent: number
  isNameValid: boolean
  isEmailValid: boolean
  isPasswordValid: boolean
  passwordStrength: PasswordStrength
  strengthScore: number
  hasMinLength: boolean
  hasLetter: boolean
  hasMixedCase: boolean
  hasDigit: boolean
  hasSpecial: boolean
  isPasswordMatch: boolean
}>()

const { t } = useI18n()
const currentStep = computed(() => {
  if (!props.isNameValid) return 'name'
  if (!props.isEmailValid) return 'email'
  return 'security'
})
</script>

<template>
  <div class="progress-panel">
    <div class="register-progress">
      <div class="d-flex justify-space-between align-center mb-2">
        <span class="text-caption font-weight-bold text-medium-emphasis text-uppercase tracking-wider">{{ t('auth.progressTitle') }}</span>
        <span class="text-caption font-weight-bold text-primary">{{ progressPercent }}%</span>
      </div>
      <div class="progress-track">
        <div class="progress-fill" :style="{ width: `${progressPercent}%` }" />
      </div>
    </div>

    <div class="register-steps">
      <div
        v-for="step in [
          { id: 'name', title: t('auth.stepNameTitle'), description: t('auth.stepNameDesc'), done: isNameValid },
          { id: 'email', title: t('auth.stepEmailTitle'), description: t('auth.stepEmailDesc'), done: isEmailValid },
          { id: 'security', title: t('auth.stepSecurityTitle'), description: '', done: isPasswordValid && isPasswordMatch },
        ]"
        :key="step.id"
        :class="['register-step', { 'is-done': step.done, 'is-current': currentStep === step.id && !step.done }]"
      >
        <div class="register-step-marker">
          <v-icon :icon="step.done ? 'mdi-check' : 'mdi-circle-small'" size="17" />
        </div>
        <div class="register-step-content">
          <div class="register-step-title">{{ step.title }}</div>
          <div v-if="step.description" class="register-step-description">{{ step.description }}</div>

          <template v-if="step.id === 'security'">
            <PasswordMeterCompact :strength="passwordStrength" :score="strengthScore" />
            <div class="register-criteria">
              <div
                v-for="criterion in [
                  { id: 'length', label: t('auth.reqMinLength'), done: hasMinLength },
                  { id: 'letter', label: t('auth.reqHasLetter'), done: hasLetter },
                  { id: 'case', label: t('auth.reqMixedCase'), done: hasMixedCase },
                  { id: 'digit', label: t('auth.reqDigit'), done: hasDigit },
                  { id: 'special', label: t('auth.reqSpecial'), done: hasSpecial },
                ]"
                :key="criterion.id"
                :class="['register-criterion', { 'is-done': criterion.done }]"
              >
                <v-icon :icon="criterion.done ? 'mdi-check' : 'mdi-circle-small'" size="15" />
                <span>{{ criterion.label }}</span>
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.progress-panel {
  container-type: inline-size;
  height: 100%;
  padding: var(--space-3) var(--space-5);
  background: transparent;
  border-left: 1px solid var(--border);
}

.tracking-wider { letter-spacing: 0.05em; }
.text-primary { color: var(--primary); }
.progress-track { width: 100%; height: 6px; overflow: hidden; border-radius: 999px; background: var(--primary-hover-overlay); }
.progress-fill { height: 100%; border-radius: 999px; background: var(--primary); transition: width 0.35s cubic-bezier(0.4, 0, 0.2, 1); }
.register-progress { margin-bottom: var(--space-5); }
.register-steps { position: relative; display: flex; flex-direction: column; gap: var(--space-4); }
.register-steps::before { position: absolute; top: 14px; bottom: 14px; left: 13px; width: 1px; background: var(--border); content: ''; }
.register-step { position: relative; display: flex; min-width: 0; align-items: flex-start; gap: var(--space-3); }
.register-step-marker { z-index: 1; display: grid; flex: 0 0 28px; width: 28px; height: 28px; place-items: center; border: 1px solid var(--border); border-radius: 50%; color: var(--text-secondary); background: var(--surface-elevated); }
.register-step.is-current .register-step-marker { color: var(--primary); border-color: var(--primary); }
.register-step.is-done .register-step-marker { color: var(--semantic-success); border-color: var(--semantic-success-border); background: color-mix(in srgb, var(--semantic-success) 12%, var(--surface)); }
.register-step-content { min-width: 0; flex: 1; padding-top: 2px; }
.register-step-title { color: var(--text-secondary); font-size: var(--type-body-size); font-weight: 500; line-height: 1.35; }
.register-step:is(.is-current, .is-done) .register-step-title { color: var(--text-primary); font-weight: 600; }
.register-step-description { margin-top: var(--space-tight); color: var(--text-secondary); font-size: var(--type-caption-size); line-height: 1.4; }
.register-criteria { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--space-1) var(--space-3); margin-top: var(--space-2); }
.register-criterion { display: flex; min-width: 0; align-items: center; gap: var(--space-1); color: var(--text-secondary); font-size: var(--type-caption-size); line-height: 1.35; }
.register-criterion span { min-width: 0; }
.register-criterion.is-done { color: var(--text-primary); }
.register-criterion .v-icon { color: var(--text-secondary); }
.register-criterion.is-done .v-icon { color: var(--semantic-success); }

@container (max-width: 420px) {
  .register-criteria { grid-template-columns: minmax(0, 1fr); }
}

@media (max-width: 960px) {
  .progress-panel { padding: var(--space-4) var(--space-5) 0; border-top: 1px solid var(--border); border-left: 0; }
}
</style>
