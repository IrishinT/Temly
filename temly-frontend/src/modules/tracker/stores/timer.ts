import { getApiErrorCode } from '@/common/api/errors'
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/common/api/client'
import type { TimeEntryResponse, StartTimerRequest, UpdateTimeEntryRequest } from '@/modules/tracker/types'

export const useTimerStore = defineStore('timer', () => {
  const activeEntry = ref<TimeEntryResponse | null>(null)
  const elapsedSeconds = ref(0)
  const isSyncing = ref(false)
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
    // Пока идёт запуск или остановка, локальное состояние новее серверного
    if (isSyncing.value) return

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
      // Ошибка сети или сервера: состояние не знаем, оставляем как есть, чтобы идущий таймер не пропал из интерфейса
    }
  }

  async function start(payload: StartTimerRequest) {
    // Мгновенно запускаем локально
    const startTime = new Date().toISOString()
    activeEntry.value = {
      id: 0,
      description: payload.description || null,
      projectId: payload.projectId || null,
      projectName: null,
      clientId: null,
      clientName: null,
      clientColor: null,
      tags: payload.tagIds ? payload.tagIds.map(id => ({ id })) : [],
      startTime,
      originalStartTime: startTime,
      endTime: null,
      duration: null,
      isRunning: true
    }

    startInterval()
    isSyncing.value = true

    try {
      const res = await api.post<TimeEntryResponse>('/timer/start', payload)
      if (activeEntry.value) {
        const { id, startTime, originalStartTime } = res.data
        activeEntry.value = { ...activeEntry.value, id, startTime, originalStartTime }
      }
      return res.data
    } catch (err: unknown) {
      activeEntry.value = null
      stopInterval()
      elapsedSeconds.value = 0

      if (getApiErrorCode(err) === 'TIMER_ALREADY_RUNNING') {
        await checkActiveTimer()
      }

      throw err
    } finally {
      isSyncing.value = false
    }
  }

  async function stop() {
    const previous = activeEntry.value
    activeEntry.value = null
    stopInterval()
    elapsedSeconds.value = 0
    isSyncing.value = true

    try {
      const res = await api.post<TimeEntryResponse>('/timer/stop')
      return res.data
    } catch (err: unknown) {
      console.error('Ошибка остановки:', err)
      // Таймер не остановился на сервере: возвращаем его в интерфейс, чтобы он не выглядел остановленным.
      // Если сервер ответил, что активного таймера нет, он уже остановлен (например, в другой вкладке)
      if (previous && getApiErrorCode(err) !== 'TIMER_NO_ACTIVE') {
        activeEntry.value = previous
        startInterval()
      }
      throw err
    } finally {
      isSyncing.value = false
    }
  }

  // Фоновое обновление на лету (debounced)
  let updateTimeout: number | null = null
  let pendingUpdate: Partial<UpdateTimeEntryRequest> = {}

  async function updateActive(payload: Partial<UpdateTimeEntryRequest>) {
    if (!activeEntry.value) return

    // Обновляем локально сразу (чтобы визуально текст не откатывался)
    if (payload.description !== undefined) activeEntry.value.description = payload.description
    if (payload.projectId !== undefined) activeEntry.value.projectId = payload.projectId
    if (payload.tagIds !== undefined) {
      const known = new Map((activeEntry.value.tags ?? []).map(tag => [tag.id, tag]))
      activeEntry.value.tags = payload.tagIds.map(id => known.get(id) ?? { id })
    }

    // Складываем все изменения в один объект
    Object.assign(pendingUpdate, payload)

    if (activeEntry.value.id === 0) return

    if (updateTimeout) clearTimeout(updateTimeout)
    updateTimeout = window.setTimeout(async () => {
      try {
        const dataToSend: UpdateTimeEntryRequest = {
          description: activeEntry.value!.description,
          projectId: activeEntry.value!.projectId,
          startTime: activeEntry.value!.startTime,
          tagIds: pendingUpdate.tagIds
        }
        await api.put(`/timer/${activeEntry.value!.id}`, dataToSend)
        // Очищаем отправленные поля
        pendingUpdate = {}
      } catch (err) {
        console.error('Ошибка фонового обновления:', err)
      }
    }, 500)
  }

  function resetLocalState() {
    if (updateTimeout) {
      clearTimeout(updateTimeout)
      updateTimeout = null
    }
    pendingUpdate = {}
    activeEntry.value = null
    stopInterval()
    elapsedSeconds.value = 0
  }

  return { activeEntry, elapsedSeconds, isRunning, isSyncing, checkActiveTimer, start, stop, updateActive, resetLocalState }
})
