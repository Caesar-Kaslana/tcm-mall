import { defineStore } from 'pinia'
import { computed, ref, watch } from 'vue'
import * as cartApi from '../api/cart'
import { streamAiChat, suggestions } from '../api/ai'
import { ElMessage } from 'element-plus'
function read(key) {
  try {
    return JSON.parse(localStorage.getItem(key))
  } catch {
    return null
  }
}
function save(key, value) {
  try {
    if (value) localStorage.setItem(key, JSON.stringify(value))
    else localStorage.removeItem(key)
  } catch {
    ElMessage.warning('浏览器存储空间不足，刷新后可能无法恢复记录')
  }
}
export const useUserStore = defineStore('user', () => {
  const token = ref(''),
    user = ref(null),
    roles = ref([]),
    permissions = ref([]),
    permissionCodes = ref([])
  const isLoggedIn = computed(() => Boolean(token.value && user.value))
  const isSuperAdmin = computed(() =>
    roles.value.some((r) => r?.code === 'admin' || r?.code === 'ROLE_ADMIN'),
  )
  const hasAdminAccess = computed(
    () => isSuperAdmin.value || permissionCodes.value.includes('admin'),
  )
  const hasPermission = (code) => isSuperAdmin.value || permissionCodes.value.includes(code)
  function setAuth(data) {
    const value = data?.token && data?.user ? data : {}
    token.value = value.token || ''
    user.value = value.user || null
    roles.value = Array.isArray(value.roles) ? value.roles : []
    permissions.value = Array.isArray(value.permissions) ? value.permissions : []
    permissionCodes.value = Array.isArray(value.permissionCodes) ? value.permissionCodes : []
  }
  setAuth(read('tcm_auth'))
  watch(
    [token, user, roles, permissions, permissionCodes],
    ([token, user, roles, permissions, permissionCodes]) => {
      save('tcm_auth', token && user ? { token, user, roles, permissions, permissionCodes } : null)
    },
    { deep: true, flush: 'sync' },
  )
  return {
    token,
    user,
    roles,
    permissions,
    permissionCodes,
    isLoggedIn,
    isSuperAdmin,
    hasAdminAccess,
    hasPermission,
    setAuth,
    clear: () => setAuth(null),
  }
})

export const useCartStore = defineStore('cart', () => {
  const items = ref([]),
    auth = useUserStore()
  const count = computed(() => items.value.reduce((sum, row) => sum + row.quantity, 0))
  let version = 0
  watch(
    () => auth.token,
    () => {
      version++
      items.value = []
    },
    { flush: 'sync' },
  )
  async function refresh() {
    const id = ++version
    if (!auth.isLoggedIn) return
    const list = await cartApi.list()
    if (id === version) items.value = list
  }
  async function add(goodsId, quantity = 1) {
    await cartApi.add(goodsId, quantity)
    ElMessage.success('已加入购物车')
    await refresh()
  }
  async function update(id, quantity) {
    await cartApi.update(id, quantity)
    await refresh()
  }
  async function remove(id) {
    await cartApi.remove(id)
    await refresh()
  }
  return { items, count, refresh, add, update, remove }
})

export const useAiStore = defineStore('ai', () => {
  const visible = ref(false),
    busy = ref(false),
    groups = ref([]),
    sessions = ref([]),
    active = ref(0)
  const auth = useUserStore()
  const key = computed(() => 'tcm_ai_' + (auth.user?.id ?? 'guest'))
  const current = computed(() => sessions.value[active.value])
  const blank = () => ({ title: '新问诊', messages: [] })
  let controller
  function persist() {
    save(key.value, { sessions: sessions.value, active: active.value })
  }
  function stop() {
    if (!controller) return
    controller.abort()
    controller = null
    current.value.messages.at(-1).note = '已停止生成'
    busy.value = false
    persist()
  }
  watch(
    key,
    (name, old) => {
      if (old) {
        controller?.abort()
        controller = null
        busy.value = false
        visible.value = false
      }
      const data = read(name)
      sessions.value = Array.isArray(data?.sessions) && data.sessions.length ? data.sessions : [blank()]
      active.value = sessions.value[data?.active] ? data.active : 0
    },
    { immediate: true, flush: 'sync' },
  )
  function select(index) {
    stop()
    active.value = index
    persist()
  }
  function newSession() {
    stop()
    if (sessions.value[0].messages.length) sessions.value.unshift(blank())
    select(0)
  }
  function clear() {
    stop()
    sessions.value = [blank()]
    active.value = 0
    save(key.value, null)
  }
  async function loadGroups() {
    if (!groups.value.length) groups.value = await suggestions()
  }
  async function send(input) {
    const question = input.trim().slice(0, 1000)
    if (!question || busy.value) return
    const session = current.value
    const history = session.messages
      .filter((m) => m.content && !m.note)
      .slice(-20)
      .map(({ role, content }) => ({ role, content }))
    if (!session.messages.length) session.title = question.slice(0, 20)
    session.messages.push(
      { role: 'user', content: question },
      { role: 'assistant', content: '', products: [] },
    )
    const answer = session.messages.at(-1)
    const request = new AbortController()
    controller = request
    busy.value = true
    await streamAiChat(question, history, {
      signal: request.signal,
      onMeta: ({ engine, disclaimer }) => {
        session.engine = engine
        session.disclaimer = disclaimer
      },
      onDelta: (text) => (answer.content += text),
      onProducts: (cards) => (answer.products = cards),
      onError: (err) => (answer.note = err.message),
    })
    if (controller === request) {
      controller = null
      busy.value = false
      persist()
    }
  }
  function ask(question) {
    visible.value = true
    stop()
    return send(question)
  }
  return {
    visible,
    busy,
    groups,
    sessions,
    current,
    active,
    loadGroups,
    select,
    newSession,
    clear,
    stop,
    ask,
    send,
  }
})
