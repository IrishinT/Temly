import { describe, it, expect } from 'vitest'
import {
  isValidPersonName,
  isValidStrictEmail,
  normalizePersonName,
  passwordLengthIssue
} from '@/common/utils/validation'

describe('passwordLengthIssue', () => {
  it('принимает пароль на границе минимальной длины', () => {
    expect(passwordLengthIssue('1234567')).toBe('short')
    expect(passwordLengthIssue('12345678')).toBeNull()
  })

  it('принимает пароль на границе максимальной длины в символах', () => {
    expect(passwordLengthIssue('a'.repeat(40))).toBeNull()
    expect(passwordLengthIssue('a'.repeat(41))).toBe('long')
  })

  it('ограничивает пароль 72 байтами, а не символами', () => {
    // Кириллица занимает 2 байта на символ: 36 символов = 72 байта
    expect(passwordLengthIssue('я'.repeat(36))).toBeNull()
    // 37 символов укладываются в 40, но не в 72 байта
    expect(passwordLengthIssue('я'.repeat(37))).toBe('long')
  })
})

describe('isValidStrictEmail', () => {
  it('принимает корректный адрес и игнорирует регистр и пробелы по краям', () => {
    expect(isValidStrictEmail('user@example.com')).toBe(true)
    expect(isValidStrictEmail('  User@Example.COM  ')).toBe(true)
  })

  it('отклоняет адреса без домена верхнего уровня и с двойной @', () => {
    expect(isValidStrictEmail('user@localhost')).toBe(false)
    expect(isValidStrictEmail('user@@example.com')).toBe(false)
  })
})

describe('person name', () => {
  it('схлопывает пробелы перед проверкой', () => {
    expect(normalizePersonName('  Анна    Петрова ')).toBe('Анна Петрова')
  })

  it('принимает имена с дефисом и апострофом', () => {
    expect(isValidPersonName("Jean-Luc O'Neil")).toBe(true)
  })

  it('отклоняет слишком короткое имя и имя с цифрами', () => {
    expect(isValidPersonName('A')).toBe(false)
    expect(isValidPersonName('Anna1')).toBe(false)
  })
})
