import { defineStore } from 'pinia'
import { ref } from 'vue'

const STORAGE_KEY = 'temly_pending_invite'

export interface PendingInviteData {
  token: string
  workspaceName?: string
  emailMasked?: string
}

function loadPendingInvite(): PendingInviteData | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    if (parsed && typeof parsed.token === 'string' && parsed.token.trim()) {
      return parsed
    }
    return null
  } catch {
    return null
  }
}

function matchesMaskPart(value: string, maskedPart: string): boolean {
  if (!maskedPart.includes('*')) return value === maskedPart
  const escaped = maskedPart.replace(/[.+?^${}()|[\]\\]/g, '\\$&').replace(/\*+/g, '.*')
  return new RegExp(`^${escaped}$`).test(value)
}

// Предварительная проверка на клиенте: отсекает явно чужой аккаунт,
// окончательную проверку всегда выполняет бэкенд
export function doesEmailMatchMask(email: string, masked: string): boolean {
  const [emailLocal, emailDomain] = email.trim().toLowerCase().split('@')
  const [maskedLocal, maskedDomain] = masked.trim().toLowerCase().split('@')

  if (!emailLocal || !emailDomain || !maskedLocal || !maskedDomain) return true

  return matchesMaskPart(emailLocal, maskedLocal) && matchesMaskPart(emailDomain, maskedDomain)
}

export const useInviteStore = defineStore('invite', () => {
  const pendingInvite = ref<PendingInviteData | null>(loadPendingInvite())

  function setPendingInvite(data: PendingInviteData) {
    const normalized: PendingInviteData = {
      token: data.token.trim(),
      workspaceName: data.workspaceName,
      emailMasked: data.emailMasked
    }
    pendingInvite.value = normalized
    localStorage.setItem(STORAGE_KEY, JSON.stringify(normalized))
  }

  function clearPendingInvite() {
    pendingInvite.value = null
    localStorage.removeItem(STORAGE_KEY)
  }

  return {
    pendingInvite,
    setPendingInvite,
    clearPendingInvite
  }
})
