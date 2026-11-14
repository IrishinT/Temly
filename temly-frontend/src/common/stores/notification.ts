import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useNotificationStore = defineStore('notification', () => {
  const isOpen = ref(false)
  const message = ref('')
  const color = ref<'error' | 'success' | 'info' | 'warning'>('error')
  const timeout = ref(4000)

  function show(msg: string, type: 'error' | 'success' | 'info' | 'warning' = 'info', duration = 4000) {
    message.value = msg
    color.value = type
    timeout.value = duration
    isOpen.value = true
  }

  function error(msg: string) {
    show(msg, 'error', 5000)
  }

  function success(msg: string) {
    show(msg, 'success', 3000)
  }

  return { isOpen, message, color, timeout, show, error, success }
})
