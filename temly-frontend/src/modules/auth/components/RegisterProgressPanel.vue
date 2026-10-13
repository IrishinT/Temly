<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { PasswordStrength } from '../composables/useRegistrationProgress'

const props = defineProps<{
  progressPercent: number
  isNameValid: boolean
  isEmailValid: boolean
  isPasswordValid: boolean
  passwordStrength: PasswordStrength
  strengthScore: number
  hasMinLength: boolean
  hasMixedCase: boolean
  hasDigitOrSpecial: boolean
  isPasswordMatch: boolean
}>()

const { t } = useI18n()

// Цвета для шкалы
const strengthColor = computed(() => {
  switch (props.passwordStrength) {
    case 'weak': return '#ef4444'
    case 'medium': return '#f59e0b'
    case 'strong': return '#22c55e'
    default: return 'rgba(255, 255, 255, 0.2)'
  }
})

// Текст шкалы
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
  <div class="progress-panel pa-6 pa-sm-8 d-flex flex-column justify-space-between h-100">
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
        <!-- Шаг 1 -->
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

        <!-- Шаг 2 -->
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

        <!-- Шаг 3 (Иконка унифицирована) -->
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

            <!-- Блок проверки пароля теперь виден всегда -->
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
                    backgroundColor: idx <= strengthScore && passwordStrength !== 'empty' 
                      ? strengthColor 
                      : 'rgba(255,255,255,0.08)'
                  }"
                ></div>
              </div>

              <!-- Чек-лист критериев -->
              <div class="criteria-list d-flex flex-column ga-2">
                <div class="criterion d-flex align-center ga-2 text-caption">
                  <v-icon :icon="hasMinLength ? 'mdi-check' : 'mdi-circle-small'" size="16" :color="hasMinLength ? 'success' : 'disabled'" />
                  <span :class="hasMinLength ? 'text-h' : 'text-medium-emphasis'">{{ t('auth.reqMinLength') }}</span>
                </div>
                <div class="criterion d-flex align-center ga-2 text-caption">
                  <v-icon :icon="hasMixedCase ? 'mdi-check' : 'mdi-circle-small'" size="16" :color="hasMixedCase ? 'success' : 'disabled'" />
                  <span :class="hasMixedCase ? 'text-h' : 'text-medium-emphasis'">{{ t('auth.reqMixedCase') }}</span>
                </div>
                <div class="criterion d-flex align-center ga-2 text-caption">
                  <v-icon :icon="hasDigitOrSpecial ? 'mdi-check' : 'mdi-circle-small'" size="16" :color="hasDigitOrSpecial ? 'success' : 'disabled'" />
                  <span :class="hasDigitOrSpecial ? 'text-h' : 'text-medium-emphasis'">{{ t('auth.reqDigitOrSpecial') }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.progress-panel {
  background: rgba(0, 0, 0, 0.15); /* Делаем фон чуть глубже для контраста */
  border-left: 1px solid var(--border);
}

.tracking-wider {
  letter-spacing: 0.05em;
}

.text-primary {
  color: var(--accent);
}

.text-h {
  color: var(--text-h);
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
  background: var(--accent);
  border-radius: 999px;
  transition: width 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}

.step-icon-wrapper {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 1px solid var(--border);
  background: var(--code-bg);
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
  background: var(--code-bg);
  border: 1px solid var(--border);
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
</style>