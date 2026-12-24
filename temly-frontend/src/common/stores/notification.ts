import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useNotificationStore = defineStore('notification', () => {
  type Notification = { message: string; color: 'error' | 'success' | 'info' | 'warning'; timeout: number }
  const queue = ref<Notification[]>([])

  function show(msg: string, type: 'error' | 'success' | 'info' | 'warning' = 'info', duration = 4000) {
    queue.value.push({ message: msg, color: type, timeout: duration })
  }

  function updateQueue(notifications: Notification[]) {
    queue.value = notifications
  }

  function error(msg: string) {
    show(msg, 'error', 5000)
  }

  function success(msg: string) {
    show(msg, 'success', 3000)
  }

  return { queue, updateQueue, show, error, success }
})
