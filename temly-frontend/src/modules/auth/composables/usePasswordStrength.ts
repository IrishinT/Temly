import { computed, type Ref } from 'vue'
import { passwordLengthIssue } from '@/common/utils/validation'

export type PasswordStrength = 'empty' | 'weak' | 'medium' | 'strong'

const HAS_LETTER = /\p{L}/u
const HAS_LOWER = /\p{Ll}/u
const HAS_UPPER = /\p{Lu}/u
const HAS_UNCASED_LETTER = /\p{Lo}/u
const HAS_DIGIT = /\p{Nd}/u
const HAS_SPECIAL = /[\p{P}\p{S}]/u

export function usePasswordStrength(passwordRef: Ref<string>) {
  const hasLetter = computed(() => HAS_LETTER.test(passwordRef.value))
  const hasCasedPair = computed(() => HAS_LOWER.test(passwordRef.value) && HAS_UPPER.test(passwordRef.value))
  const hasUncased = computed(() => HAS_UNCASED_LETTER.test(passwordRef.value))
  const hasCaseOrUncased = computed(() => hasCasedPair.value || hasUncased.value)
  const hasDigit = computed(() => HAS_DIGIT.test(passwordRef.value))
  const hasSpecial = computed(() => HAS_SPECIAL.test(passwordRef.value))

  const hasMinLength = computed(() => passwordRef.value.length >= 8)
  const lengthIssue = computed(() => passwordLengthIssue(passwordRef.value))

  const diversityScore = computed(() => {
    let score = 0
    if (hasCaseOrUncased.value) score++
    if (hasDigit.value) score++
    if (hasSpecial.value) score++
    return score
  })

  const isValidComplexity = computed(() => {
    return hasMinLength.value && lengthIssue.value === null && hasLetter.value && diversityScore.value >= 2
  })

  const strength = computed<PasswordStrength>(() => {
    if (!passwordRef.value) return 'empty'
    if (!hasLetter.value || diversityScore.value <= 1 || !hasMinLength.value) return 'weak'
    if (diversityScore.value === 2) return 'medium'
    return 'strong'
  })

  return {
    hasLetter,
    hasMinLength,
    lengthIssue,
    hasCaseOrUncased,
    hasDigit,
    hasSpecial,
    diversityScore,
    isValidComplexity,
    strength
  }
}
