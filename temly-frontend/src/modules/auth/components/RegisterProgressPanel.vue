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
  uiKitDemo?: boolean
}>()

const { t } = useI18n()

const currentStep = computed(() => {
  if (!props.isNameValid) return 'name'
  if (!props.isEmailValid) return 'email'
  if (!props.isPasswordValid || !props.isPasswordMatch) return 'security'
  return 'security'
})

const strengthColor = computed(() => {
  switch (props.passwordStrength) {
    case 'weak': return '#ef4444'
    case 'medium': return '#f59e0b'
    case 'strong': return '#22c55e'
    default: return 'rgba(255, 255, 255, 0.2)'
  }
})

const strengthLabel = computed(() => {
  switch (props.passwordStrength) {
    case 'weak': return t('auth.strengthWeak')
    case 'medium': return t('auth.strengthMedium')
    case 'strong': return t('auth.strengthStrong')
    default: return ''
  }
})
</script>

<template>
  <div :class="['progress-panel pa-6 pa-sm-8 d-flex flex-column justify-space-between h-100', { 'ui-kit-auth-progress-panel': uiKitDemo }]">
    <template v-if="uiKitDemo">
      <div class="ui-kit-auth-onboarding">
        <div class="ui-kit-auth-onboarding-progress">
          <div class="d-flex justify-space-between align-center mb-2">
            <span class="text-caption font-weight-bold text-medium-emphasis text-uppercase tracking-wider">{{ t('auth.progressTitle') }}</span>
            <span class="text-caption font-weight-bold text-primary">{{ progressPercent }}%</span>
          </div>
          <div class="progress-track"><div class="progress-fill" :style="{ width: `${progressPercent}%` }" /></div>
        </div>

        <div class="ui-kit-auth-onboarding-steps">
          <div v-for="step in [
            { id: 'name', title: t('auth.stepNameTitle'), description: t('auth.stepNameDesc'), done: isNameValid },
            { id: 'email', title: t('auth.stepEmailTitle'), description: t('auth.stepEmailDesc'), done: isEmailValid },
            { id: 'security', title: t('auth.stepSecurityTitle'), description: '', done: isPasswordValid && isPasswordMatch },
          ]" :key="step.id" :class="['ui-kit-auth-onboarding-step', { 'is-done': step.done, 'is-current': currentStep === step.id && !step.done }]">
            <div class="ui-kit-auth-step-marker">
              <v-icon :icon="step.done ? 'mdi-check' : 'mdi-circle-small'" size="17" />
            </div>
            <div class="ui-kit-auth-step-content">
              <div class="ui-kit-auth-step-title">{{ step.title }}</div>
              <div v-if="step.description" class="ui-kit-auth-step-description">{{ step.description }}</div>

              <template v-if="step.id === 'security'">
                <PasswordMeterCompact :strength="passwordStrength" :score="strengthScore" ui-kit-demo />
                <div class="ui-kit-auth-criteria">
                  <div v-for="criterion in [
                    { id: 'length', label: t('auth.reqMinLength'), done: hasMinLength },
                    { id: 'letter', label: t('auth.reqHasLetter'), done: hasLetter },
                    { id: 'case', label: t('auth.reqMixedCase'), done: hasMixedCase },
                    { id: 'digit', label: t('auth.reqDigit'), done: hasDigit },
                    { id: 'special', label: t('auth.reqSpecial'), done: hasSpecial },
                  ]" :key="criterion.id" :class="['ui-kit-auth-criterion', { 'is-done': criterion.done }]">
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

    <template v-else>
    <div>
      <!-- 1. Процент готовности и полоска -->
      <div class="mb-8">
        <div class="d-flex justify-space-between align-center mb-3">
          <span class="text-caption font-weight-bold text-medium-emphasis text-uppercase tracking-wider">
            {{ t('auth.progressTitle') }}
          </span>
          <span class="text-caption font-weight-bold text-primary">
            {{ progressPercent }}%
          </span>
        </div>

        <div class="progress-track">
          <div
            class="progress-fill"
            :style="{ width: `${progressPercent}%` }"
          ></div>
        </div>
      </div>

      <!-- 2. Список шагов -->
      <div class="steps-list d-flex flex-column ga-6">
        <!-- Шаг 1: Имя -->
        <div class="step-item d-flex align-start ga-3">
          <div class="step-icon-wrapper flex-shrink-0" :class="{ 'is-done': isNameValid }">
            <v-icon
              :icon="isNameValid ? 'mdi-check' : 'mdi-circle-small'"
              size="18"
              :color="isNameValid ? 'success' : 'medium-emphasis'"
            />
          </div>
          <div class="step-content">
            <div class="step-title font-weight-medium" :class="{ 'text-h': isNameValid }">
              {{ t('auth.stepNameTitle') }}
            </div>
            <div class="step-desc text-caption text-medium-emphasis">
              {{ t('auth.stepNameDesc') }}
            </div>
          </div>
        </div>

        <!-- Шаг 2: Email -->
        <div class="step-item d-flex align-start ga-3">
          <div class="step-icon-wrapper flex-shrink-0" :class="{ 'is-done': isEmailValid }">
            <v-icon
              :icon="isEmailValid ? 'mdi-check' : 'mdi-circle-small'"
              size="18"
              :color="isEmailValid ? 'success' : 'medium-emphasis'"
            />
          </div>
          <div class="step-content">
            <div class="step-title font-weight-medium" :class="{ 'text-h': isEmailValid }">
              {{ t('auth.stepEmailTitle') }}
            </div>
            <div class="step-desc text-caption text-medium-emphasis">
              {{ t('auth.stepEmailDesc') }}
            </div>
          </div>
        </div>

        <!-- Шаг 3: Пароль и безопасность -->
        <div class="step-item d-flex align-start ga-3">
          <div class="step-icon-wrapper flex-shrink-0" :class="{ 'is-done': isPasswordValid }">
            <v-icon
              :icon="isPasswordValid ? 'mdi-check' : 'mdi-circle-small'"
              size="18"
              :color="isPasswordValid ? 'success' : 'medium-emphasis'"
            />
          </div>

          <div class="step-content flex-grow-1">
            <div class="step-title font-weight-medium mb-2" :class="{ 'text-h': isPasswordValid }">
              {{ t('auth.stepSecurityTitle') }}
            </div>

            <div class="password-meter-box pa-4 rounded-lg">
              <div class="d-flex justify-space-between align-center mb-2">
                <span class="text-caption text-medium-emphasis">{{ t('auth.strengthLabel') }}</span>
                <span class="text-caption font-weight-bold" :style="{ color: strengthColor }">
                  {{ strengthLabel }}
                </span>
              </div>

              <!-- 3-сегментная шкала -->
              <div class="meter-segments d-flex ga-1 mb-3">
                <div
                  v-for="idx in 3"
                  :key="idx"
                  class="meter-segment flex-1-1"
                  :style="{
                    backgroundColor: idx <= strengthScore && passwordStrength !== 'weak'
                      ? strengthColor
                      : idx === 1 && passwordStrength === 'weak'
                        ? strengthColor
                        : 'rgba(255,255,255,0.08)'
                  }"
                ></div>
              </div>

              <!-- Чек-лист критериев -->
              <div class="criteria-list d-flex flex-column ga-2">
                <!-- Обязательное 1: Длина -->
                <div class="criterion d-flex align-center ga-2 text-caption">
                  <v-icon
                    :icon="hasMinLength ? 'mdi-check' : 'mdi-circle-small'"
                    size="16"
                    :color="hasMinLength ? 'success' : 'disabled'"
                  />
                  <span :class="hasMinLength ? 'text-h' : 'text-medium-emphasis'">
                    {{ t('auth.reqMinLength') }}
                  </span>
                </div>

                <!-- Обязательное 2: Буква -->
                <div class="criterion d-flex align-center ga-2 text-caption">
                  <v-icon
                    :icon="hasLetter ? 'mdi-check' : 'mdi-circle-small'"
                    size="16"
                    :color="hasLetter ? 'success' : 'disabled'"
                  />
                  <span :class="hasLetter ? 'text-h' : 'text-medium-emphasis'">
                    {{ t('auth.reqHasLetter') }}
                  </span>
                </div>

                <!-- Дружелюбная подсказка группы условий -->
                <div class="diversity-heading text-caption text-medium-emphasis font-weight-medium mt-1">
                  {{ t('auth.reqDiversityHint') }}
                </div>

                <!-- Условие 1: Регистр -->
                <div class="criterion d-flex align-center ga-2 text-caption pl-1">
                  <v-icon
                    :icon="hasMixedCase ? 'mdi-check' : 'mdi-circle-small'"
                    size="16"
                    :color="hasMixedCase ? 'success' : 'disabled'"
                  />
                  <span :class="hasMixedCase ? 'text-h' : 'text-medium-emphasis'">
                    {{ t('auth.reqMixedCase') }}
                  </span>
                </div>

                <!-- Условие 2: Цифра -->
                <div class="criterion d-flex align-center ga-2 text-caption pl-1">
                  <v-icon
                    :icon="hasDigit ? 'mdi-check' : 'mdi-circle-small'"
                    size="16"
                    :color="hasDigit ? 'success' : 'disabled'"
                  />
                  <span :class="hasDigit ? 'text-h' : 'text-medium-emphasis'">
                    {{ t('auth.reqDigit') }}
                  </span>
                </div>

                <!-- Условие 3: Спецсимвол -->
                <div class="criterion d-flex align-center ga-2 text-caption pl-1">
                  <v-icon
                    :icon="hasSpecial ? 'mdi-check' : 'mdi-circle-small'"
                    size="16"
                    :color="hasSpecial ? 'success' : 'disabled'"
                  />
                  <span :class="hasSpecial ? 'text-h' : 'text-medium-emphasis'">
                    {{ t('auth.reqSpecial') }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    </template>
  </div>
</template>

<style scoped>
.progress-panel {
  background: rgba(0, 0, 0, 0.15);
  border-left: 1px solid var(--ui-kit-border);
}

.tracking-wider {
  letter-spacing: 0.05em;
}

.text-primary {
  color: var(--ui-kit-primary);
}

.text-h {
  color: var(--ui-kit-text-primary);
}

.progress-track {
  width: 100%;
  height: 6px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.07);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: var(--ui-kit-primary);
  border-radius: 999px;
  transition: width 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}

.step-icon-wrapper {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-surface);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 1px;
  transition: all 0.25s ease;
}

.step-icon-wrapper.is-done {
  border-color: rgba(34, 197, 94, 0.4);
  background: rgba(34, 197, 94, 0.12);
}

.step-title {
  font-size: 0.95rem;
  line-height: 1.3;
}

.step-desc {
  font-size: 0.8rem;
  line-height: 1.35;
}

.password-meter-box {
  background: var(--ui-kit-surface);
  border: 1px solid var(--ui-kit-border);
}

.meter-segments {
  height: 4px;
}

.meter-segment {
  border-radius: 2px;
  transition: background-color 0.25s ease;
}

.criteria-list .criterion {
  line-height: 1.2;
}

.diversity-heading {
  line-height: 1.3;
}
</style>
