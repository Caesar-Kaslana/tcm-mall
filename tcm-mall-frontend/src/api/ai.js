import http from '../utils/request'
import { parseSseChunk } from '../utils/mall'
import { useUserStore } from '../store'
export const suggestions = () => http.get('/ai/suggestions')
export const chat = (message, history = []) => http.post('/ai/chat', { message, history })
export async function streamAiChat(
  message,
  history,
  { signal, onMeta, onDelta, onProducts, onDone, onError } = {},
) {
  let reader
  try {
    const { token } = useUserStore()
    const response = await fetch('/api/ai/chat/stream', {
      method: 'POST',
      signal,
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
        ...(token ? { Authorization: 'Bearer ' + token } : {}),
      },
      body: JSON.stringify({ message, history }),
    })
    if (!response.ok || !response.headers.get('content-type')?.includes('text/event-stream')) {
      const body = await response.json().catch(() => null)
      throw new Error(body?.message || '导购服务暂时不可用')
    }
    const decoder = new TextDecoder()
    reader = response.body.getReader()
    let buffer = ''
    while (!signal?.aborted) {
      const { done, value } = await reader.read()
      const { events, rest } = parseSseChunk(
        buffer + decoder.decode(value, { stream: !done }) + (done ? '\n\n' : ''),
      )
      buffer = rest
      for (const { event, data } of events) {
        if (signal?.aborted) return
        if (event === 'done') {
          onDone?.()
          return
        }
        if (!['meta', 'delta', 'products', 'error'].includes(event)) continue
        const payload = JSON.parse(data)
        if (event === 'meta') onMeta?.(payload)
        if (event === 'delta') onDelta?.(payload.content)
        if (event === 'products') onProducts?.(payload)
        if (event === 'error') throw new Error(payload.message || '生成失败')
      }
      if (done) throw new Error('连接中断，请重新提问')
    }
  } catch (err) {
    if (!signal?.aborted) onError?.(err)
  } finally {
    await reader?.cancel().catch(() => {})
  }
}
