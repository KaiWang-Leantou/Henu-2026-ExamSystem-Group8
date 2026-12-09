import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { ElNotification } from 'element-plus'
import { openNoticeStream, type NoticeEvent, type NoticePayload } from '@/api/notify'

export interface NoticeItem {
  id: number
  event: NoticeEvent
  message: string
  level: string
  time: number
  read: boolean
}

let seq = 0
let source: EventSource | null = null

export const useNotifyStore = defineStore('notify', () => {
  const items = ref<NoticeItem[]>([])
  const connected = ref(false)

  const unread = computed(() => items.value.filter((i) => !i.read).length)

  function toast(event: NoticeEvent, payload: NoticePayload) {
    if (event === 'connected') return
    // 交卷提醒交给列表即可，弹窗会打扰监考
    if (event === 'answer.submit') return
    ElNotification({
      title: '考试通知',
      message: payload.message,
      type: payload.level === 'warning' ? 'warning' : payload.level === 'success' ? 'success' : 'info',
      duration: 6000,
      position: 'bottom-right'
    })
  }

  function add(event: NoticeEvent, payload: NoticePayload) {
    if (event === 'connected') {
      connected.value = true
      return
    }
    items.value.unshift({
      id: ++seq,
      event,
      message: payload.message,
      level: payload.level || 'info',
      time: payload.time || Date.now(),
      read: false
    })
    if (items.value.length > 50) {
      items.value = items.value.slice(0, 50)
    }
    toast(event, payload)
  }

  function connect() {
    if (source) return
    source = openNoticeStream(
      (event, payload) => add(event, payload),
      (state) => {
        connected.value = state
      }
    )
  }

  function disconnect() {
    source?.close()
    source = null
    connected.value = false
  }

  function markAllRead() {
    items.value.forEach((i) => {
      i.read = true
    })
  }

  function clear() {
    items.value = []
  }

  return { items, connected, unread, connect, disconnect, markAllRead, clear }
})
