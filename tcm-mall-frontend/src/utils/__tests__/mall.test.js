// @vitest-environment jsdom
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { calcShipping, parseSseChunk, renderMarkdown, imagePath, ORDER_STATUS_MAP } from '../mall'
import { streamAiChat } from '../../api/ai'
describe('运费与凑单', () => {
  it.each([
    [199, 0, 0, 199],
    [199.01, 0, 0, 199.01],
    [198.99, 12, 0.01, 210.99],
    [32.2, 12, 166.8, 44.2],
    [0, 12, 199, 12],
  ])('%s 元', (amount, fee, gap, total) => {
    expect(calcShipping(amount)).toEqual({ fee, gap, total })
  })
  it('金额按分计算', () => expect(calcShipping(0.1 + 0.2).gap).toBe(198.7))
  it('售后状态与取消状态互不混淆', () =>
    expect(ORDER_STATUS_MAP.slice(4)).toEqual(['已取消', '退款审核中', '已退款']))
})
describe('内容安全', () => {
  it('安全渲染标题、列表、加粗与横线', () => {
    const html = renderMarkdown(
      '## 本草\n\n- **黄芪**\n\n---\n\n<script>alert(1)</script>\n<img src=x onerror=alert(1)>\n\n[链接](javascript:alert(1))',
    )
    expect(html).toContain('<h2>本草</h2>')
    expect(html).toContain('<strong>黄芪</strong>')
    expect(html).toContain('<ul>')
    expect(html).toContain('<hr')
    expect(html).not.toMatch(/script|onerror|javascript:|<img/i)
  })
  it('只允许图片资源路径和 HTTP(S)', () => {
    expect(imagePath('/uploads/pic.png')).toBe('/uploads/pic.png')
    expect(imagePath('/images/goods/goji.png')).toBe('/images/goods/goji.png')
    for (const path of [
      'javascript:alert(1)',
      '/uploads/../test.png',
      '//attacker.test',
      'data:text/html,x',
    ])
      expect(imagePath(path)).toBe('/seal.svg')
  })
})
const stream =
  ': keepalive\r\nevent:meta\r\ndata: {"engine":"local-rag",\r\ndata: "disclaimer":"仅供参考"}\r\n\r\nevent: delta\ndata:{"content":"本草"}\n\nevent:products\ndata:[{"id":1}]\n\nevent:done\ndata:{"finish":true}\n\n'
describe('流式问答', () => {
  beforeEach(() => setActivePinia(createPinia()))
  afterEach(() => vi.unstubAllGlobals())
  it('支持 CRLF、注释、多行数据和任意跨片边界', () => {
    for (let i = 0; i <= stream.length; i++) {
      const first = parseSseChunk(stream.slice(0, i))
      const last = parseSseChunk(first.rest + stream.slice(i))
      const events = [...first.events, ...last.events]
      expect(last.rest).toBe('')
      expect(events.map((e) => e.event)).toEqual(['meta', 'delta', 'products', 'done'])
      expect(events.map((e) => JSON.parse(e.data))).toEqual([
        { engine: 'local-rag', disclaimer: '仅供参考' },
        { content: '本草' },
        [{ id: 1 }],
        { finish: true },
      ])
    }
  })
  it('逐字节读取中文、按序调用回调', async () => {
    const body = new ReadableStream({
      start(controller) {
        for (const byte of new TextEncoder().encode(stream)) controller.enqueue(Uint8Array.of(byte))
        controller.close()
      },
    })
    vi.stubGlobal(
      'fetch',
      vi.fn(
        async () =>
          new Response(body, { headers: { 'content-type': 'text/event-stream;charset=UTF-8' } }),
      ),
    )
    const results = []
    await streamAiChat('推荐', [], {
      onMeta: (m) => results.push(m.engine),
      onDelta: (d) => results.push(d),
      onProducts: (p) => results.push(p),
      onDone: () => results.push('done'),
      onError: (e) => results.push(e),
    })
    expect(results).toEqual(['local-rag', '本草', [{ id: 1 }], 'done'])
  })
  it('主动停止后不显示错误或触发完成', async () => {
    const controller = new AbortController(),
      callback = vi.fn()
    vi.stubGlobal(
      'fetch',
      vi.fn(
        (url, { signal }) =>
          new Promise((_, reject) => signal.addEventListener('abort', () => reject(signal.reason))),
      ),
    )
    const task = streamAiChat('停止', [], {
      signal: controller.signal,
      onError: callback,
      onDone: callback,
    })
    controller.abort()
    await task
    expect(callback).not.toHaveBeenCalled()
  })
  it('将限流错误交给界面', async () => {
    vi.stubGlobal('fetch', async () => new Response('{"message":"稍后重试"}', { status: 429 }))
    const onError = vi.fn()
    await streamAiChat('推荐', [], { onError })
    expect(onError.mock.calls[0][0].message).toBe('稍后重试')
  })
})
