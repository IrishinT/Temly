import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/api/client'
import type { TimeEntryResponse, StartTimerRequest, UpdateTimeEntryRequest } from '@/types/api'

export const useTimerStore = defineStore('timer', () => {
  const activeEntry = ref<TimeEntryResponse | null>(null)
  const elapsedSeconds = ref(0)
  const isSyncing = ref(false)
  let intervalId: number | null = null

  // Храним ссылку на текущий промис запуска, чтобы избежать гонки запросов
  let startPromise: Promise<TimeEntryResponse> | null = null
  let isStopping = false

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
    isStopping = false
    const optimisticStartTime = new Date().toISOString()

    // 1. Мгновенно запускаем локально
    activeEntry.value = {
      id: 0,
      description: payload.description || null,
      projectId: payload.projectId || null,
      projectName: null,
      startTime: optimisticStartTime,
      endTime: null,
      duration: null
    }
    startInterval()

    isSyncing.value = true
    startPromise = api.post<TimeEntryResponse>('/timer/start', payload)
      .then((res) => {
        // Если пользователь успел нажать "Стоп" пока запрос летел — не воскрешаем таймер
        if (isStopping || !activeEntry.value) {
          api.post('/timer/stop').catch(() => {})
          return res.data
        }
        activeEntry.value = res.data
        return res.data
      })
      .catch((err) => {
        activeEntry.value = null
        stopInterval()
        elapsedSeconds.value = 0
        throw err
      })
      .finally(() => {
        isSyncing.value = false
        startPromise = null
      })

    return startPromise
  }

  async function stop() {
    isStopping = true
    activeEntry.value = null
    stopInterval()
    elapsedSeconds.value = 0

    // Если старт еще в процессе — ждем его завершения перед остановкой
    if (startPromise) {
      try {
        await startPromise
      } catch {
        return null
      }
    }

    isSyncing.value = true
    try {
      const res = await api.post<TimeEntryResponse>('/timer/stop')
      return res.data
    } catch (err) {
      console.error('Ошибка остановки:', err)
      throw err
    } finally {
      isSyncing.value = false
      isStopping = false
    }
  }

  async function updateActive(payload: Partial<UpdateTimeEntryRequest>) {
    if (!activeEntry.value && !startPromise) return

    // Обновляем локально сразу
    if (activeEntry.value) {
      if (payload.description !== undefined) activeEntry.value.description = payload.description
      if (payload.projectId !== undefined) activeEntry.value.projectId = payload.projectId
    }

    // Если таймер еще только создается на бэке — дожидаемся получения реального ID
    if (startPromise) {
      await startPromise
    }

    if (!activeEntry.value || activeEntry.value.id === 0) return

    try {
      await api.put<TimeEntryResponse>(`/timer/${activeEntry.value.id}`, {
        description: activeEntry.value.description,
        projectId: activeEntry.value.projectId,
        startTime: activeEntry.value.startTime
      })
    } catch (err) {
      console.error('Ошибка фонового обновления:', err)
    }
  }

  return { activeEntry, elapsedSeconds, isRunning, isSyncing, checkActiveTimer, start, stop, updateActive }
})