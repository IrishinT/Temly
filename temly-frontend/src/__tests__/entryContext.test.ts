import { describe, it, expect } from 'vitest'
import { canEditReportEntry } from '@/modules/tracker/utils/entryContext'

describe('canEditReportEntry', () => {
  it('OWNER и ADMIN правят чужие записи', () => {
    expect(canEditReportEntry(true, 1, 7)).toBe(true)
  })

  it('участник и менеджер правят только свои записи', () => {
    expect(canEditReportEntry(false, 7, 7)).toBe(true)
    expect(canEditReportEntry(false, 1, 7)).toBe(false)
  })
})
