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
    // Мгновенно запускаем локально
    activeEntry.value = {
      id: 0,
      description: payload.description || null,
      projectId: payload.projectId || null,
      projectName: null,
      clientId: null,
      clientName: null,
      clientColor: null,
      tags: payload.tagIds ? payload.tagIds.map(id => ({ id } as any)) : [],
      startTime: new Date().toISOString(),
      endTime: null,
      duration: null,
      isRunning: true
    }
    
    startInterval()
    isSyncing.value = true

    try {
      const res = await api.post<TimeEntryResponse>('/timer/start', payload)
      if (activeEntry.value) {
        activeEntry.value = { ...activeEntry.value, id: res.data.id, startTime: res.data.startTime }
      }
      return res.data
    } catch (err: any) {
      activeEntry.value = null
      stopInterval()
      elapsedSeconds.value = 0

      if (err.response?.data?.code === 'TIMER_ALREADY_RUNNING') {
        await checkActiveTimer()
      }

      throw err
    } finally {
      isSyncing.value = false
    }
  }

  async function stop() {
    activeEntry.value = null
    stopInterval()
    elapsedSeconds.value = 0
    isSyncing.value = true

    try {
      const res = await api.post<TimeEntryResponse>('/timer/stop')
      return res.data
    } catch (err) {
      console.error('Ошибка остановки:', err)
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

  return { activeEntry, elapsedSeconds, isRunning, isSyncing, checkActiveTimer, start, stop, updateActive }
})