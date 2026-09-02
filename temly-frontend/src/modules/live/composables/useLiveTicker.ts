import { ref, onMounted, onUnmounted } from 'vue'

// Глобальная переменная, живет вне компонента
const currentTimestamp = ref(Date.now())
let subscribers = 0
let intervalId: number | null = null

function startTicker() {
  if (intervalId === null) {
    intervalId = window.setInterval(() => {
      currentTimestamp.value = Date.now()
    }, 1000)
  }
}

function stopTicker() {
  if (intervalId !== null && subscribers === 0) {
    clearInterval(intervalId)
    intervalId = null
  }
}

export function useLiveTicker() {
  onMounted(() => {
    subscribers++
    startTicker()
  })

  onUnmounted(() => {
    subscribers--
    stopTicker()
  })

  // Форматирование "HH:mm:ss" из секунд
  function formatSeconds(sec: number): string {
    if (sec <= 0) return '00:00:00'
    const h = Math.floor(sec / 3600).toString().padStart(2, '0')
    const m = Math.floor((sec % 3600) / 60).toString().padStart(2, '0')
    const s = Math.floor(sec % 60).toString().padStart(2, '0')
    return `${h}:${m}:${s}`
  }

  // Считаем разницу между стартом таймера и текущей секундой
  function getElapsedSeconds(startTimeIso: string): number {
    const startMs = new Date(startTimeIso).getTime()
    return Math.max(0, Math.floor((currentTimestamp.value - startMs) / 1000))
  }

  // Расчет "Сколько минут/часов назад" для пользователей на паузе
  function getAgoText(endTimeIso: string): string {
    const endMs = new Date(endTimeIso).getTime()
    const diffSec = Math.max(0, Math.floor((currentTimestamp.value - endMs) / 1000))
    
    if (diffSec < 60) return 'только что'
    const mins = Math.floor(diffSec / 60)
    if (mins < 60) return `${mins} мин`
    
    const hours = Math.floor(mins / 60)
    if (hours < 24) return `${hours} ч ${mins % 60} мин`
    return `${Math.floor(hours / 24)} дн`
  }

  return {
    currentTimestamp,
    formatSeconds,
    getElapsedSeconds,
    getAgoText
  }
}