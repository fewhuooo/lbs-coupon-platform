import { ref } from 'vue'

export interface ToastItem {
  id: number
  text: string
  type: 'success' | 'error' | 'info'
}

const toasts = ref<ToastItem[]>([])
let nextId = 1

export function useToast() {
  const show = (text: string, type: ToastItem['type'] = 'info', duration = 2600) => {
    const id = nextId++
    toasts.value.push({ id, text, type })
    window.setTimeout(() => {
      toasts.value = toasts.value.filter((t) => t.id !== id)
    }, duration)
  }

  return {
    toasts,
    success: (text: string) => show(text, 'success'),
    error: (text: string) => show(text, 'error', 3400),
    info: (text: string) => show(text, 'info'),
  }
}
