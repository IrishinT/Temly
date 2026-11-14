import { describe, it, expect } from 'vitest'
import { ref } from 'vue'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'

function check(password: string) {
  return usePasswordStrength(ref(password))
}

describe('usePasswordStrength', () => {
  it('оценивает силу пароля по количеству классов символов', () => {
    expect(check('').strength.value).toBe('empty')
    expect(check('password').strength.value).toBe('weak')
    expect(check('Password').strength.value).toBe('weak')
    expect(check('Password1').strength.value).toBe('medium')
    expect(check('Password1!').strength.value).toBe('strong')
  })

  it('считает ненумерованные буквы (например, японские) регистровой парой', () => {
    expect(check('こんにちは世界1').strength.value).toBe('medium')
  })

  it('считает пароль слабым без буквы или короче минимума', () => {
    expect(check('12345678!').strength.value).toBe('weak')
    expect(check('Pass1!').strength.value).toBe('weak')
  })

  it('допускает пароль, если есть длина, буква и два класса символов', () => {
    expect(check('Passw0rd').isValidComplexity.value).toBe(true)
    expect(check('Password').isValidComplexity.value).toBe(false)
    expect(check('Password1' + 'a'.repeat(32)).isValidComplexity.value).toBe(false)
  })
})
