<script setup lang="ts">
import { computed, ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import PasswordInput from '@/common/components/PasswordInput.vue'
import RegisterProgressPanel from '@/modules/auth/components/RegisterProgressPanel.vue'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'

const mode = ref<'login' | 'register' | 'recovery' | 'reset'>('login')
const name = ref('Алексей Смирнов')
const email = ref('alex@example.invalid')
const password = ref('TemlyDemo2026!')
const passwordConfirmation = ref('TemlyDemo2026')
const showValidation = ref(false)
const feedback = ref<'success' | 'error' | null>(null)
const closureState = ref<'ready' | 'loading' | 'success' | 'error' | 'invalid'>('ready')
const { hasLetter, hasMinLength, hasDigit, hasSpecial, diversityScore, isValidComplexity, strength } = usePasswordStrength(password)
const nameValid = computed(() => name.value.trim().length >= 2)
const emailValid = computed(() => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value))
const passwordMatch = computed(() => password.value === passwordConfirmation.value)
const progress = computed(() => Math.round(([nameValid.value, emailValid.value, isValidComplexity.value, passwordMatch.value].filter(Boolean).length / 4) * 100))

function submit() {
  showValidation.value = true
  if ((mode.value === 'register' || mode.value === 'reset') && (!isValidComplexity.value || !passwordMatch.value)) {
    feedback.value = 'error'
    return
  }
  if (mode.value === 'register' && (!nameValid.value || !emailValid.value)) {
    feedback.value = 'error'
    return
  }
  if (mode.value === 'login' && (!emailValid.value || !password.value)) {
    feedback.value = 'error'
    return
  }
  if (mode.value === 'recovery' && !emailValid.value) {
    feedback.value = 'error'
    return
  }
  feedback.value = 'success'
}

function cancelClosure() {
  closureState.value = 'loading'
  window.setTimeout(() => { closureState.value = 'success' }, 800)
}
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h2 class="text-h6 font-weight-bold">Авторизация и регистрация</h2>
          <p class="text-body-2 text-medium-emphasis mb-0">Локальная демонстрация без отправки данных.</p>
        </div>
        <v-btn-toggle v-model="mode" mandatory divided density="compact" class="flex-wrap h-auto">
          <v-btn value="login" class="text-none">Вход</v-btn>
          <v-btn value="register" class="text-none">Регистрация</v-btn>
          <v-btn value="recovery" class="text-none">Восстановление</v-btn>
          <v-btn value="reset" class="text-none">Новый пароль</v-btn>
        </v-btn-toggle>
      </div>

      <v-row>
        <v-col cols="12" :md="mode === 'register' ? 7 : 12">
          <div class="ui-kit-fill-demo d-flex flex-column ga-3">
            <UiKitFormControls fill="dark">
            <v-text-field v-if="mode === 'register'" v-model="name" label="Имя" :error="showValidation && !nameValid" :error-messages="showValidation && !nameValid ? ['Введите имя не короче двух символов'] : []" />
            <v-text-field v-if="mode !== 'reset'" v-model="email" label="Электронная почта" type="email" autocomplete="email" :error="showValidation && !emailValid" :error-messages="showValidation && !emailValid ? ['Проверьте адрес электронной почты'] : []" />
            <template v-if="mode === 'login' || mode === 'register' || mode === 'reset'">
              <label class="ui-kit-fill-label d-block mb-1">{{ mode === 'reset' ? 'Новый пароль' : 'Пароль' }}</label>
              <PasswordInput v-model="password" :autocomplete="mode === 'login' ? 'current-password' : 'new-password'" />
              <div v-if="mode === 'register' || mode === 'reset'">
                <label class="ui-kit-fill-label d-block mb-1" for="ui-kit-register-confirm">Повторите пароль</label>
                <PasswordInput id="ui-kit-register-confirm" v-model="passwordConfirmation" autocomplete="new-password" />
                <div v-if="showValidation && !passwordMatch" class="text-error text-caption mt-1">Пароли не совпадают.</div>
              </div>
            </template>
            </UiKitFormControls>
          </div>
          <v-alert v-if="feedback === 'error'" type="error" variant="tonal" class="mt-3">Проверьте поля формы и попробуйте ещё раз.</v-alert>
          <v-alert v-else-if="feedback === 'success'" type="success" variant="tonal" class="mt-3">
            {{ mode === 'recovery' ? 'Показан пример отправки письма для восстановления.' : 'Проверка формы прошла. Запрос не отправлялся.' }}
          </v-alert>
          <div class="d-flex flex-wrap ga-2 mt-4">
            <UiKitButton kind="primary" @click="submit">{{ mode === 'register' ? 'Создать аккаунт' : mode === 'recovery' ? 'Отправить ссылку' : mode === 'reset' ? 'Сохранить пароль' : 'Войти' }}</UiKitButton>
            <UiKitButton kind="ghost" @click="feedback = null; showValidation = false">Сбросить состояние</UiKitButton>
          </div>
        </v-col>

        <v-col v-if="mode === 'register'" cols="12" md="5" class="pa-0">
          <RegisterProgressPanel
            :progress-percent="progress"
            :is-name-valid="nameValid"
            :is-email-valid="emailValid"
            :is-password-valid="isValidComplexity"
            :password-strength="strength"
            :strength-score="diversityScore"
            :has-min-length="hasMinLength"
            :has-letter="hasLetter"
            :has-mixed-case="diversityScore > 0 && /[a-z]/.test(password) && /[A-ZА-Я]/.test(password)"
            :has-digit="hasDigit"
            :has-special="hasSpecial"
            :is-password-match="passwordMatch"
          />
        </v-col>
      </v-row>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h3 class="text-subtitle-1 font-weight-bold mb-3">Подтверждение электронной почты</h3>
      <div class="d-flex flex-wrap ga-3">
        <v-alert type="info" variant="tonal" class="flex-1-1">Письмо отправлено на alex@example.invalid. Проверьте входящие.</v-alert>
        <v-alert type="success" variant="tonal" class="flex-1-1">Адрес электронной почты подтверждён.</v-alert>
        <v-alert type="warning" variant="tonal" class="flex-1-1">Ссылка подтверждения истекла. Можно запросить новую.</v-alert>
        <v-alert type="error" variant="tonal" class="flex-1-1">Не удалось подтвердить адрес. Ссылка недействительна.</v-alert>
      </div>
      <div class="d-flex flex-wrap ga-2 mt-3">
        <UiKitButton kind="primary" @click="feedback = 'success'">Отправить письмо повторно</UiKitButton>
        <UiKitButton kind="ghost" @click="feedback = null">Вернуться ко входу</UiKitButton>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h3 class="text-subtitle-1 font-weight-bold">Отмена закрытия аккаунта</h3>
          <p class="text-body-2 text-medium-emphasis mb-0">Состояния отдельного экрана отмены по ссылке из письма.</p>
        </div>
        <v-btn-toggle v-model="closureState" mandatory divided density="compact" class="flex-wrap h-auto">
          <v-btn value="ready" class="text-none">Ссылка</v-btn>
          <v-btn value="loading" class="text-none">Загрузка</v-btn>
          <v-btn value="success" class="text-none">Успех</v-btn>
          <v-btn value="error" class="text-none">Ошибка</v-btn>
          <v-btn value="invalid" class="text-none">Недействительна</v-btn>
        </v-btn-toggle>
      </div>
      <v-card class="bg-surface-elevated rounded-xl border pa-5 mx-auto" max-width="520" elevation="0">
        <template v-if="closureState === 'success'">
          <h4 class="text-h6 font-weight-bold mb-2">Закрытие аккаунта отменено</h4>
          <p class="text-body-2 text-medium-emphasis">Аккаунт активен. Перенаправление ко входу…</p>
          <UiKitButton kind="primary">Вернуться ко входу</UiKitButton>
        </template>
        <template v-else>
          <h4 class="text-h6 font-weight-bold mb-2">Отменить закрытие аккаунта?</h4>
          <p class="text-body-2 text-medium-emphasis">Если срок ещё не истёк, аккаунт и рабочие пространства останутся доступны.</p>
          <v-alert v-if="closureState === 'error'" type="error" variant="tonal" class="mb-3">Не удалось обработать ссылку. Попробуйте открыть её ещё раз.</v-alert>
          <v-alert v-else-if="closureState === 'invalid'" type="warning" variant="tonal" class="mb-3">Ссылка недействительна или срок её действия закончился.</v-alert>
          <div class="d-flex flex-wrap ga-2">
            <UiKitButton kind="primary" :loading="closureState === 'loading'" :disabled="closureState === 'invalid'" @click="cancelClosure">Отменить закрытие</UiKitButton>
            <UiKitButton kind="secondary">Ко входу</UiKitButton>
          </div>
        </template>
      </v-card>
    </v-card>
  </div>
</template>
