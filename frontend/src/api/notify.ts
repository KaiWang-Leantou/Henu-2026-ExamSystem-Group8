export type NoticeEvent =
  | 'connected'
  | 'exam.start'
  | 'exam.finish'
  | 'exam.remind'
  | 'answer.submit'

export interface NoticePayload {
  message: string
  level: 'info' | 'success' | 'warning' | 'error'
  time: number
  detail?: unknown
}

const EVENTS: NoticeEvent[] = [
  'connected',
  'exam.start',
  'exam.finish',
  'exam.remind',
  'answer.submit'
]

export function openNoticeStream(
  onEvent: (event: NoticeEvent, payload: NoticePayload) => void,
  onState: (connected: boolean) => void
): EventSource {
  const source = new EventSource('/api/notify/stream')

  const handler = (name: NoticeEvent) => (e: MessageEvent) => {
    let payload: NoticePayload
    try {
      payload = JSON.parse(e.data) as NoticePayload
    } catch {
      payload = { message: String(e.data), level: 'info', time: Date.now() }
    }
    onEvent(name, payload)
  }

  EVENTS.forEach((name) => source.addEventListener(name, handler(name)))

  source.onopen = () => onState(true)
  source.onerror = () => onState(false)

  return source
}
