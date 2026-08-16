import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/api/client'
import type { TimeEntryResponse, StartTimerRequest } from '@/types/api'

export const useTimerStore = defineStore('timer', () => {
  const activeEntry = ref<TimeEntryResponse | null>(null)
  const elapsedSeconds = ref(0)
  let intervalId: number | null = null

  const isRunning = computed(() => !!activeEntry.value)

  function updateElapsed() {
    if (!activeEntry.value) {
      elapsedSeconds.value = 0
      return
    }
    const start = new Date(activeEntry.value.startTime).getTime()
    const now = Date.now()
    elapsedSeconds.value = Math.max(0, Math.floor((now - start) / 1000))
  }

  function startInterval() {
    stopInterval()
    updateElapsed()
    intervalId = window.setInterval(updateElapsed, 1000)
  }

  function stopInterval() {
    if (intervalId) {
      clearInterval(intervalId)
      intervalId = null
    }
  }

  async function checkActiveTimer() {
    try {
      const res = await api.get<TimeEntryResponse>('/timer/get')
      if (res.status === 200 && res.data) {
        activeEntry.value = res.data
        startInterval()
      } else {
        activeEntry.value = null
        stopInterval()
      }
    } catch {
      activeEntry.value = null
      stopInterval()
    }
  }

  async function start(payload: StartTimerRequest) {
    const res = await api.post<TimeEntryResponse>('/timer/start', payload)
    activeEntry.value = res.data
    startInterval()
    return res.data
  }

  async function stop() {
    if (!activeEntry.value) return null
    const res = await api.post<TimeEntryResponse>('/timer/stop')
    activeEntry.value = null
    stopInterval()
    elapsedSeconds.value = 0
    return res.data
  }

  return { activeEntry, elapsedSeconds, isRunning, checkActiveTimer, start, stop }
})