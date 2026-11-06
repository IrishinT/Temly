import { computed, type Ref } from 'vue'
import { isValidPersonName, isValidStrictEmail, passwordLengthIssue } from '@/common/utils/validation'

export interface RegistrationFormState {
  firstName: Ref<string>
  lastName: Ref<string>
  email: Ref<string>
  password: Ref<string>
  confirmPassword: Ref<string>
}

export type PasswordStrength = 'empty' | 'weak' | 'medium' | 'strong'

export function useRegistrationProgress(form: RegistrationFormState) {
  // 1. Проверка имени и фамилии
  const isFirstNameValid = computed(() => isValidPersonName(form.firstName.value))
  const isLastNameValid = computed(() => isValidPersonName(form.lastName.value))
  const isNameValid = computed(() => isFirstNameValid.value && isLastNameValid.value)

  // 2. Проверка email
  const isEmailValid = computed(() => isValidStrictEmail(form.email.value))

  // 3. Детальные критерии пароля
  const hasMinLength = computed(() => form.password.value.length >= 8)
  // Слишком короткий или длинный (40 символов / 72 байта) пароль
  const passwordLengthError = computed(() => passwordLengthIssue(form.password.value))

  // Проверка разного регистра для любого языка
  const hasMixedCase = computed(() => {
    const val = form.password.value
    return /\p{Ll}/u.test(val) && /\p{Lu}/u.test(val)
  })

  // Цифры, знаки препинания, символы ИЛИ буквы без регистра (китайские иероглифы, иврит, арабский)
  const hasDigitOrSpecial = computed(() => {
    const val = form.password.value
    return /[\p{Nd}\p{P}\p{S}\p{Lo}]/u.test(val)
  })

  const isPasswordMatch = computed(() => {
    return (
      form.password.value.length > 0 &&
      form.confirmPassword.value.length > 0 &&
      form.password.value === form.confirmPassword.value
    )
  })

  // Оценка надежности пароля (очки 0-3)
  const strengthScore = computed(() => {
    const val = form.password.value
    if (!val) return 0

    let score = 0
    if (hasMinLength.value) score++
    if (hasMixedCase.value) score++
    if (hasDigitOrSpecial.value) score++

    return score
  })

  const passwordStrength = computed<PasswordStrength>(() => {
    if (!form.password.value) return 'empty'
    if (strengthScore.value <= 1) return 'weak'
    if (strengthScore.value === 2) return 'medium'
    return 'strong'
  })

  // Пароль считается приемлемым, если он хотя бы "средний", длина от 8 и совпадает с подтверждением
  const isPasswordValid = computed(() => {
    return (
      strengthScore.value >= 2 &&
      hasMinLength.value &&
      passwordLengthError.value === null &&
      isPasswordMatch.value
    )
  })

  // 4. Общий прогресс формы (в процентах)
  const progressPercent = computed(() => {
    let percent = 0
    if (isNameValid.value) percent += 33
    if (isEmailValid.value) percent += 33
    if (isPasswordValid.value) percent += 34
    return percent
  })

  // Итоговая валидность для активации кнопки "Зарегистрироваться"
  const isFormValid = computed(() => {
    return isNameValid.value && isEmailValid.value && isPasswordValid.value
  })

  return {
    isFirstNameValid,
    isLastNameValid,
    isNameValid,
    isEmailValid,
    hasMinLength,
    passwordLengthError,
    hasMixedCase,
    hasDigitOrSpecial,
    isPasswordMatch,
    passwordStrength,
    strengthScore,
    isPasswordValid,
    progressPercent,
    isFormValid
  }
}