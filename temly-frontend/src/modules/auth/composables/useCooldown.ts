import { ref, onScopeDispose } from 'vue'

// Обратный отсчет в секундах для кнопок повторной отправки
export function useCooldown() {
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

  onScopeDispose(stopTimer)

  return { cooldown, startCooldown }
}
