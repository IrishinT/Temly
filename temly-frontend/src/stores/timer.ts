import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/api/client'
import type { TimeEntryResponse, StartTimerRequest, UpdateTimeEntryRequest } from '@/types/api'

export const useTimerStore = defineStore('timer', () => {
  const activeEntry = ref<TimeEntryResponse | null>(null)
  const elapsedSeconds = ref(0)
  const isSyncing = ref(false)
  let intervalId: number | null = null

  // Изолированное состояние для точной синхронизации с сервером
  let pendingSyncState: Partial<TimeEntryResponse> | null = null

  // Очереди промисов для устранения race conditions (состояния гонки запросов)
  let startPromise: Promise<TimeEntryResponse> | null = null
  let updatePromise: Promise<void> = Promise.resolve() 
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
        pendingSyncState = { ...res.data }
        startInterval()
      } else {
        activeEntry.value = null
        pendingSyncState = null
        stopInterval()
      }
    } catch {
      activeEntry.value = null
      pendingSyncState = null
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
    
    // Копируем стартовое состояние для фоновой синхронизации
    pendingSyncState = { ...activeEntry.value }
    startInterval()

    isSyncing.value = true
    startPromise = api.post<TimeEntryResponse>('/timer/start', payload)
      .then((res) => {
        // Если успели нажать "Стоп"
        if (isStopping || !pendingSyncState) {
          api.post('/timer/stop').catch(() => {})
          return res.data
        }

        // ВАЖНО: сохраняем свежий ID, но НЕ ПЕРЕЗАПИСЫВАЕМ ввод пользователя пустым ответом
        pendingSyncState.id = res.data.id
        pendingSyncState.startTime = res.data.startTime

        if (activeEntry.value) {
          activeEntry.value = { 
            ...activeEntry.value, // сохраняем все, что пользователь уже успел ввести!
            id: res.data.id,
            startTime: res.data.startTime
          }
        }
        
        return res.data
      })
      .catch((err) => {
        activeEntry.value = null
        pendingSyncState = null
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
    
    // Мгновенно убираем таймер из UI
    activeEntry.value = null
    stopInterval()
    elapsedSeconds.value = 0

    // Ожидаем завершения старта и сохранения ВСЕХ введенных данных из очереди
    if (startPromise) {
      try { await startPromise } catch {}
    }
    try { await updatePromise } catch {}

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
      pendingSyncState = null
    }
  }

  async function updateActive(payload: Partial<UpdateTimeEntryRequest>) {
    if (!pendingSyncState) return

    // Обновляем локально сразу (Optimistic UI)
    if (activeEntry.value) {
      if (payload.description !== undefined) activeEntry.value.description = payload.description
      if (payload.projectId !== undefined) activeEntry.value.projectId = payload.projectId
    }

    // Сохраняем последнее актуальное состояние для отправки
    if (payload.description !== undefined) pendingSyncState.description = payload.description
    if (payload.projectId !== undefined) pendingSyncState.projectId = payload.projectId

    // Добавляем запрос в строгую очередь (Promise Chain)
    updatePromise = updatePromise.then(async () => {
      if (startPromise) {
        try { await startPromise } catch {}
      }
      
      // К этому моменту ID уже будет > 0 благодаря startPromise
      if (!pendingSyncState || pendingSyncState.id === 0) return

      try {
        // Всегда отправляем самое последнее накопленное состояние (решает проблему гонки запросов)
        await api.put<TimeEntryResponse>(`/timer/${pendingSyncState.id}`, {
          description: pendingSyncState.description,
          projectId: pendingSyncState.projectId,
          startTime: pendingSyncState.startTime
        })
      } catch (err) {
        console.error('Ошибка фонового обновления:', err)
      }
    })
  }

  return { activeEntry, elapsedSeconds, isRunning, isSyncing, checkActiveTimer, start, stop, updateActive }
})