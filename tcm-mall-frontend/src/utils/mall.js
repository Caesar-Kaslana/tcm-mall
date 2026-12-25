import { marked } from 'marked'
import DOMPurify from 'dompurify'

export const ORDER_STATUS_MAP = [
  '待付款',
  '待发货',
  '待收货',
  '已完成',
  '已取消',
  '退款审核中',
  '已退款',
]
export const PAY_METHODS = { WECHAT: '微信支付', ALIPAY: '支付宝', BALANCE: '余额支付' }
export const money = (amount) => '¥' + Number(amount).toFixed(2)
export const dateTime = (value) => value?.replace('T', ' ').slice(0, 16)
export const addressText = (a) =>
  [a.province, a.city, a.district, a.detailAddress].filter(Boolean).join(' ')
export function calcShipping(goodsAmount) {
  const cents = Math.max(0, Math.round(Number(goodsAmount) * 100))
  const remaining = Math.max(0, 19900 - cents)
  const fee = remaining ? 12 : 0
  return { fee, gap: remaining / 100, total: (cents + fee * 100) / 100 }
}
export function imagePath(value) {
  const path = String(value || '').trim()
  if (/^\/(?:images|uploads)\/[\w./-]+\.(?:png|webp|jpe?g|gif)$/i.test(path) && !path.includes('..'))
    return path
  if (/^https?:\/\/[^\\\s]+$/i.test(path)) {
    try {
      return new URL(path).href
    } catch {}
  }
  return '/seal.svg'
}
export function renderMarkdown(text) {
  return DOMPurify.sanitize(marked.parse(text || '', { async: false, breaks: true }), {
    ALLOWED_TAGS: [
      'p',
      'br',
      'h1',
      'h2',
      'h3',
      'h4',
      'hr',
      'ol',
      'ul',
      'li',
      'b',
      'em',
      'strong',
      'a',
      'pre',
      'code',
      'blockquote',
      'table',
      'thead',
      'tbody',
      'th',
      'td',
      'tr',
      'del',
    ],
    ALLOWED_ATTR: ['href', 'title'],
    ALLOW_DATA_ATTR: false,
    ALLOWED_URI_REGEXP: /^https?:\/\//i,
  })
}
// Retain the original incomplete frame, including a possible split CRLF.
export function parseSseChunk(input) {
  const events = []
  const boundary = /(?:\r\n|(?<!\r)\n|\r(?!\n))(?:\r\n|\n|\r(?!\n|$))/g
  let start = 0,
    match
  while ((match = boundary.exec(input))) {
    let event = 'message'
    const data = []
    for (const line of input.slice(start, match.index).split(/\r\n|\n|\r/)) {
      if (line.startsWith(':')) continue
      const pos = line.indexOf(':')
      const name = pos < 0 ? line : line.slice(0, pos)
      const value = pos < 0 ? '' : line.slice(pos + 1).replace(/^ /, '')
      if (name === 'event') event = value
      if (name === 'data') data.push(value)
    }
    if (data.length) events.push({ event, data: data.join('\n') })
    start = boundary.lastIndex
  }
  return { events, rest: input.slice(start) }
}
