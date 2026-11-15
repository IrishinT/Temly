import { getApiErrorData, getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import type { ResendVerificationRequest, ResendVerificationResponse } from '@/modules/auth/types'
import { useCooldown } from './useCooldown'

// Запасной интервал, если сервер не вернул retryAfterSeconds
const FALLBACK_COOLDOWN_SECONDS = 60

export function useResendVerification() {
  const { t } = useI18n()
  const notify = useNotificationStore()

  const isResending = ref(false)
  const { cooldown, startCooldown } = useCooldown()

  // Интервал берем из ответа сервера: он растет с каждой попыткой
  async function resend(email: string) {
    if (cooldown.value > 0 || isResending.value) return
    isResending.value = true
    try {
      const payload: ResendVerificationRequest = { email }
      const res = await api.post<ResendVerificationResponse>('/auth/resend-verification', payload)
      notify.success(t('auth.resendSuccess'))
      startCooldown(res.data?.retryAfterSeconds || FALLBACK_COOLDOWN_SECONDS)
    } catch (err: unknown) {
      if (getApiErrorStatus(err) === 429) {
        const data = getApiErrorData<{ retryAfterSeconds?: number }>(err)
        startCooldown(data?.retryAfterSeconds || FALLBACK_COOLDOWN_SECONDS)
      } else {
        notify.error(getApiErrorMessage(err) || t('auth.resendError'))
      }
    } finally {
      isResending.value = false
    }
  }

  return { isResending, cooldown, resend }
}
