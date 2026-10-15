import { ref, onScopeDispose } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import type { ResendVerificationRequest, ResendVerificationResponse } from '@/modules/auth/types'

// Запасной интервал, если сервер не вернул retryAfterSeconds
const FALLBACK_COOLDOWN_SECONDS = 60

export function useResendVerification() {
  const { t } = useI18n()
  const notify = useNotificationStore()

  const isResending = ref(false)
  const cooldown = ref(0)
  let timerId: number | null = null

  function stopTimer() {
    if (timerId !== null) {
      clearInterval(timerId)
      timerId = null
    }
  }

  function startCooldown(seconds: number) {
    stopTimer()
    cooldown.value = seconds
    timerId = window.setInterval(() => {
      cooldown.value -= 1
      if (cooldown.value <= 0) stopTimer()
    }, 1000)
  }

  // Интервал берем из ответа сервера: он растет с каждой попыткой
  async function resend(email: string) {
    if (cooldown.value > 0 || isResending.value) return
    isResending.value = true
    try {
      const payload: ResendVerificationRequest = { email }
      const res = await api.post<ResendVerificationResponse>('/auth/resend-verification', payload)
      notify.success(t('auth.resendSuccess'))
      startCooldown(res.data?.retryAfterSeconds || FALLBACK_COOLDOWN_SECONDS)
    } catch (err: any) {
      if (err.response?.status === 429) {
        startCooldown(err.response.data?.retryAfterSeconds || FALLBACK_COOLDOWN_SECONDS)
      } else {
        notify.error(err.response?.data?.message || t('auth.resendError'))
      }
    } finally {
      isResending.value = false
    }
  }

  onScopeDispose(stopTimer)

  return { isResending, cooldown, resend }
}
