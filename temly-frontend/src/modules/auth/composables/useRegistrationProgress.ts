import { computed, type Ref } from 'vue'
import { isValidPersonName, isValidStrictEmail } from '@/common/utils/validation'
import { usePasswordStrength, type PasswordStrength } from './usePasswordStrength'

export type { PasswordStrength }

export interface RegistrationFormState {
  firstName: Ref<string>
  lastName: Ref<string>
  email: Ref<string>
  password: Ref<string>
  confirmPassword: Ref<string>
}

export function useRegistrationProgress(form: RegistrationFormState) {
  // 1. Проверка имени и фамилии
  const isFirstNameValid = computed(() => isValidPersonName(form.firstName.value))
  const isLastNameValid = computed(() => isValidPersonName(form.lastName.value))
  const isNameValid = computed(() => isFirstNameValid.value && isLastNameValid.value)

  // 2. Проверка email
  const isEmailValid = computed(() => isValidStrictEmail(form.email.value))
  
  const passwordCheck = usePasswordStrength(form.password)

  const isPasswordMatch = computed(() => {
    return (
      form.password.value.length > 0 &&
      form.confirmPassword.value.length > 0 &&
      form.password.value === form.confirmPassword.value
    )
  })

  const isPasswordValid = computed(() => {
    return passwordCheck.isValidComplexity.value && isPasswordMatch.value
  })

  // Общий прогресс формы (в процентах)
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
    hasMinLength: passwordCheck.hasMinLength,
    hasLetter: passwordCheck.hasLetter,
    passwordLengthError: passwordCheck.lengthIssue,
    hasMixedCase: passwordCheck.hasCaseOrUncased,
    hasDigit: passwordCheck.hasDigit,
    hasSpecial: passwordCheck.hasSpecial,
    isPasswordMatch,
    passwordStrength: passwordCheck.strength,
    strengthScore: passwordCheck.diversityScore,
    isPasswordValid,
    progressPercent,
    isFormValid
  }
}