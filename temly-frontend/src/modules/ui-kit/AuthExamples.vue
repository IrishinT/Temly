<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitDialogActions from '@/common/components/UiKitDialogActions.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import RegisterProgressPanel from '@/modules/auth/components/RegisterProgressPanel.vue'
import PasswordMeterCompact from '@/modules/auth/components/PasswordMeterCompact.vue'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'
import { useNotificationStore } from '@/common/stores/notification'
import ChangePasswordDialog from '@/modules/profile/components/ChangePasswordDialog.vue'
import AccountClosureDialog from '@/modules/profile/components/AccountClosureDialog.vue'
import { demoMembers, today } from './demoData'
import UiKitPasswordField from './components/UiKitPasswordField.vue'
import UiKitAuthStatusIcon from './components/UiKitAuthStatusIcon.vue'

const mode = ref<'login' | 'register' | 'recovery' | 'reset'>('login')
const name = ref('Алексей Смирнов')
const email = ref('alex@example.invalid')
const password = ref('TemlyDemo2026!')
const passwordConfirmation = ref('TemlyDemo2026')
const showValidation = ref(false)
const feedback = ref<'success' | 'error' | null>(null)
const emailConfirmationState = ref<'pending' | 'loading' | 'success' | 'expired' | 'error'>('pending')
const resendCooldown = ref(0)
let resendTimer: number | undefined
const closureState = ref<'ready' | 'loading' | 'success' | 'error' | 'invalid'>('ready')
const passwordDialog = ref(false)
const closureDialog = ref(false)
const notify = useNotificationStore()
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

function resendConfirmation() {
  if (resendCooldown.value > 0) return
  emailConfirmationState.value = 'loading'
  window.setTimeout(() => {
    emailConfirmationState.value = 'pending'
    notify.success('Письмо отправлено повторно.')
    resendCooldown.value = 5
    resendTimer = window.setInterval(() => {
      resendCooldown.value -= 1
      if (resendCooldown.value <= 0 && resendTimer !== undefined) {
        window.clearInterval(resendTimer)
        resendTimer = undefined
      }
    }, 1000)
  }, 650)
}

function returnToLogin() {
  mode.value = 'login'
  emailConfirmationState.value = 'pending'
  feedback.value = null
  showValidation.value = false
}

onUnmounted(() => {
  if (resendTimer !== undefined) window.clearInterval(resendTimer)
})
</script>

<template>
  <div class="d-flex flex-column ga-4 ui-kit-auth-examples">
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
          <div class="ui-kit-fill-demo">
            <UiKitFormControls fill="light">
              <div class="d-flex flex-column ga-3">
                <div v-if="mode === 'register'" class="d-flex flex-column ga-1">
                  <label for="ui-kit-auth-name" class="ui-kit-fill-label">Имя</label>
                  <v-text-field id="ui-kit-auth-name" v-model="name" aria-label="Имя" hide-details="auto" :error="showValidation && !nameValid" :error-messages="showValidation && !nameValid ? ['Введите имя не короче двух символов'] : []" />
                </div>
                <div v-if="mode !== 'reset'" class="d-flex flex-column ga-1">
                  <label for="ui-kit-auth-email" class="ui-kit-fill-label">Электронная почта</label>
                  <v-text-field id="ui-kit-auth-email" v-model="email" aria-label="Электронная почта" type="email" autocomplete="email" hide-details="auto" :error="showValidation && !emailValid" :error-messages="showValidation && !emailValid ? ['Проверьте адрес электронной почты'] : []" />
                </div>
                <template v-if="mode === 'login' || mode === 'register' || mode === 'reset'">
                  <div class="d-flex flex-column ga-1">
                    <label for="ui-kit-auth-password" class="ui-kit-fill-label">{{ mode === 'reset' ? 'Новый пароль' : 'Пароль' }}</label>
                    <UiKitPasswordField
                      id="ui-kit-auth-password"
                      v-model="password"
                      :aria-label="mode === 'reset' ? 'Новый пароль' : 'Пароль'"
                      :autocomplete="mode === 'login' ? 'current-password' : 'new-password'"
                      hide-details="auto"
                      :invalid="showValidation && (mode === 'login' ? !password : !isValidComplexity)"
                      :error-messages="mode === 'login' ? ['Введите пароль.'] : ['Пароль не соответствует требованиям.']"
                    />
                  </div>
                  <div v-if="mode === 'register' || mode === 'reset'" class="d-flex flex-column ga-1">
                    <label for="ui-kit-register-confirm" class="ui-kit-fill-label">Повторите пароль</label>
                    <UiKitPasswordField
                      id="ui-kit-register-confirm"
                      v-model="passwordConfirmation"
                      aria-label="Повторите пароль"
                      autocomplete="new-password"
                      hide-details="auto"
                      :invalid="showValidation && !passwordMatch"
                      :error-messages="['Пароли не совпадают.']"
                    />
                  </div>
                </template>
              </div>
            </UiKitFormControls>
          </div>
          <v-alert v-if="feedback === 'error'" type="error" variant="tonal" class="ui-kit-auth-feedback ui-kit-auth-feedback--error mt-3">Проверьте поля формы и попробуйте ещё раз.</v-alert>
          <v-alert v-else-if="feedback === 'success'" type="success" variant="tonal" class="ui-kit-auth-feedback ui-kit-auth-feedback--success mt-3">
            {{ mode === 'recovery' ? 'Показан пример отправки письма для восстановления.' : 'Проверка формы прошла. Запрос не отправлялся.' }}
          </v-alert>
          <div class="d-flex flex-wrap ga-2 mt-4">
            <UiKitButton kind="primary" @click="submit">{{ mode === 'register' ? 'Создать аккаунт' : mode === 'recovery' ? 'Отправить ссылку' : mode === 'reset' ? 'Сохранить пароль' : 'Войти' }}</UiKitButton>
            <UiKitButton kind="ghost" @click="feedback = null; showValidation = false">Сбросить состояние</UiKitButton>
          </div>
        </v-col>

        <v-col v-if="mode === 'register'" cols="12" md="5" class="pa-0">
          <RegisterProgressPanel
            ui-kit-demo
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
      <h3 class="text-subtitle-1 font-weight-bold mb-3">Пароль и безопасность</h3>
      <div class="ui-kit-fill-demo">
        <UiKitFormControls fill="light">
          <label for="ui-kit-auth-demo-password" class="ui-kit-fill-label">Демонстрационный пароль</label>
          <UiKitPasswordField id="ui-kit-auth-demo-password" v-model="password" autocomplete="off" />
        </UiKitFormControls>
      </div>
      <PasswordMeterCompact :strength="strength" :score="diversityScore" ui-kit-demo />
      <div class="d-flex flex-wrap ga-2 mt-4">
        <UiKitButton kind="outlined" @click="passwordDialog = true">Открыть форму смены пароля</UiKitButton>
        <UiKitButton kind="semantic-soft" semantic="error" @click="closureDialog = true">Закрытие аккаунта</UiKitButton>
      </div>
      <ChangePasswordDialog v-model="passwordDialog" :change-password="() => { passwordDialog = false }" ui-kit-demo />
      <AccountClosureDialog
        v-model="closureDialog"
        ui-kit-demo
        :scenario="{
          owners: [{ id: 1, name: 'Демонстрационное пространство', isPersonal: false, role: 'OWNER' }],
          members: { 1: demoMembers },
          deadline: today.add(7, 'day').toISOString()
        }"
      />
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h3 class="text-subtitle-1 font-weight-bold">Подтверждение электронной почты</h3>
          <p class="text-body-2 text-medium-emphasis mb-0">Экран ожидания и результаты проверки ссылки.</p>
        </div>
        <v-btn-toggle v-model="emailConfirmationState" mandatory divided density="compact" class="flex-wrap h-auto">
          <v-btn value="pending" class="text-none">Ожидание</v-btn>
          <v-btn value="loading" class="text-none">Проверка</v-btn>
          <v-btn value="success" class="text-none">Успех</v-btn>
          <v-btn value="expired" class="text-none">Истекла</v-btn>
          <v-btn value="error" class="text-none">Ошибка</v-btn>
        </v-btn-toggle>
      </div>

      <v-card class="ui-kit-auth-confirmation-card mx-auto" max-width="520" elevation="0">
        <template v-if="emailConfirmationState === 'pending' || emailConfirmationState === 'loading'">
          <UiKitAuthStatusIcon tone="info" icon="mdi-email-check-outline" />
          <h4 class="text-h6 font-weight-bold mb-2">Подтвердите ваш email</h4>
          <p class="text-body-2 text-medium-emphasis mb-1">Мы отправили письмо с подтверждением на адрес:</p>
          <p class="text-body-1 font-weight-medium mb-3">{{ email }}</p>
          <p class="text-body-2 text-medium-emphasis mb-4">Откройте ссылку из письма, чтобы активировать учётную запись.</p>
          <div class="d-flex flex-column ga-2">
            <UiKitButton kind="primary" block :loading="emailConfirmationState === 'loading'" :disabled="resendCooldown > 0" prepend-icon="mdi-email-sync-outline" @click="resendConfirmation">
              {{ resendCooldown > 0 ? `Повторная отправка через ${resendCooldown} сек.` : 'Отправить письмо повторно' }}
            </UiKitButton>
            <UiKitButton kind="ghost" block @click="returnToLogin">Вернуться ко входу</UiKitButton>
          </div>
        </template>
        <template v-else-if="emailConfirmationState === 'success'">
          <UiKitAuthStatusIcon tone="success" icon="mdi-check-decagram-outline" />
          <h4 class="text-h6 font-weight-bold mb-2">Почта успешно подтверждена</h4>
          <p class="text-body-2 text-medium-emphasis mb-4">Теперь можно войти в аккаунт.</p>
          <UiKitButton kind="primary" block @click="returnToLogin">Вернуться ко входу</UiKitButton>
        </template>
        <template v-else>
          <UiKitAuthStatusIcon :tone="emailConfirmationState === 'expired' ? 'warning' : 'error'" :icon="emailConfirmationState === 'expired' ? 'mdi-clock-alert-outline' : 'mdi-email-alert-outline'" />
          <h4 class="text-h6 font-weight-bold mb-2">{{ emailConfirmationState === 'expired' ? 'Ссылка подтверждения истекла' : 'Не удалось подтвердить адрес' }}</h4>
          <p class="text-body-2 text-medium-emphasis mb-4">{{ emailConfirmationState === 'expired' ? 'Запросите новое письмо и откройте ссылку из него.' : 'Ссылка недействительна. Запросите новое письмо или вернитесь ко входу.' }}</p>
          <div class="d-flex flex-column ga-2">
            <UiKitButton v-if="emailConfirmationState === 'expired'" kind="primary" block :loading="false" prepend-icon="mdi-email-sync-outline" @click="emailConfirmationState = 'pending'; resendConfirmation()">Отправить письмо повторно</UiKitButton>
            <UiKitButton kind="ghost" block @click="returnToLogin">Вернуться ко входу</UiKitButton>
          </div>
        </template>
      </v-card>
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
          <h4 class="text-h6 font-weight-bold mb-2">Удаление отменено</h4>
          <p class="text-body-2 text-medium-emphasis">Аккаунт активен. Перенаправление ко входу…</p>
          <UiKitButton kind="primary" block @click="returnToLogin">Вернуться ко входу</UiKitButton>
        </template>
        <template v-else-if="closureState === 'invalid'">
          <div class="text-center">
            <UiKitAuthStatusIcon tone="warning" icon="mdi-link-variant-off" />
            <h4 class="text-h5 font-weight-bold mb-2">Ссылка недействительна</h4>
            <p class="text-body-2 text-medium-emphasis mb-5">Ссылка отсутствует, имеет неверный формат или срок отмены истёк. Отменить удаление по ней нельзя.</p>
          </div>
          <UiKitButton kind="primary" block @click="returnToLogin">Вернуться ко входу</UiKitButton>
        </template>
        <template v-else>
          <template v-if="closureState === 'error'">
            <div class="text-center">
              <UiKitAuthStatusIcon tone="error" icon="mdi-alert-circle-outline" />
              <h4 class="text-h5 font-weight-bold mb-2">Не удалось отменить запрос</h4>
              <p class="text-body-2 text-medium-emphasis mb-5">Не удалось обработать ссылку. Повторите попытку или вернитесь ко входу.</p>
            </div>
          </template>
          <template v-else>
            <h4 class="text-h6 font-weight-bold mb-2">Отменить удаление аккаунта?</h4>
            <p class="text-body-2 text-medium-emphasis mb-4">Если срок ещё не истёк, аккаунт и рабочие пространства останутся доступны.</p>
          </template>
          <UiKitDialogActions layout="form">
            <template #cancel><UiKitButton kind="secondary" intent="cancel" @click="returnToLogin">Ко входу</UiKitButton></template>
            <UiKitButton kind="primary" intent="confirm" :loading="closureState === 'loading'" @click="cancelClosure">{{ closureState === 'error' ? 'Повторить попытку' : 'Отменить удаление' }}</UiKitButton>
          </UiKitDialogActions>
        </template>
      </v-card>
    </v-card>
  </div>
</template>
