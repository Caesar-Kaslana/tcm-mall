// @vitest-environment jsdom
import { it, expect, vi, beforeEach, afterEach, describe } from 'vitest'
import AdminLayout from '../../views/admin/Layout.vue'
import AiPanel from '../AiPanel.vue'
import GoodsList from '../../views/front/GoodsList.vue'
import Orders from '../../views/front/Order.vue'
import AdminGoods from '../../views/admin/Goods.vue'
import AdminPurchase from '../../views/admin/Purchase.vue'
import AdminReview from '../../views/admin/Review.vue'
import { useAiStore } from '../../store'
import AuthCard from '../AuthCard.vue'
import { createPinia } from 'pinia'
import { mount, flushPromises } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore, useCartStore } from '../../store'
import http from '../../utils/request'
import Checkout from '../Checkout.vue'
const original = http.defaults.adapter
let wrapper
function pageRouter(component) {
  return createRouter({ history: createMemoryHistory(), routes: [{ path: '/', component }] })
}

it('商品查询支持回显子分类和重置筛选', async () => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/goods', component: {} }],
  })
  await router.push('/goods?keyword=茶&categoryId=8&sort=sales_desc&minPrice=10')
  const requests = []
  http.defaults.adapter = async (config) => {
    const categories = [
      { id: 3, name: '药食同源', parentId: 0 },
      { id: 8, name: '养生茶', parentId: 3 },
    ]
    if (config.url === '/goods/list') requests.push(config.params)
    const data = config.url === '/goods/category/list' ? categories : { list: [], total: 0 }
    return { config, status: 200, data: { code: 200, data } }
  }
  wrapper = mount(GoodsList, { global: { plugins: [createPinia(), router] } })
  await flushPromises()
  expect(wrapper.findAll('.chip.active').map((el) => el.text())).toEqual([
    '药食同源',
    '养生茶',
    '销量优先',
  ])
  expect(requests[0]).toMatchObject({ keyword: '茶', minPrice: 10, categoryId: 8 })
  await wrapper
    .findAll('button')
    .find((b) => b.text() === '重置')
    .trigger('click')
  await flushPromises()
  expect(router.currentRoute.value.fullPath).toBe('/goods')
  expect(requests.at(-1)).toMatchObject({ keyword: '', sort: 'default', pageNum: 1 })
})
beforeEach(() => {
  vi.stubGlobal('localStorage', jsdom.window.localStorage)
  localStorage.clear()
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
})
afterEach(() => {
  wrapper?.unmount()
  vi.unstubAllEnvs()
  vi.unstubAllGlobals()
  http.defaults.adapter = original
})
it('快捷提问展示流式答案和商品，可以切换问诊并直接加入购物车', async () => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: {} }],
  })
  await router.push('/ai')
  const pinia = createPinia()
  useUserStore(pinia).setAuth({ token: 'demo', user: { id: 8 } })
  const product = { id: 5, name: '艾灸仪', price: 399, stock: 8 }
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config.url)
    const data =
      config.url === '/ai/suggestions'
        ? [{ title: '送礼推荐', questions: ['推荐礼品'] }]
        : config.url === '/cart/list'
          ? [{ goodsId: 5, quantity: 1 }]
          : {}
    return { config, status: 200, data: { code: 200, data } }
  }
  const frames = [
    ['meta', { engine: 'local-rag' }],
    ['delta', { content: '**推荐**' }],
    ['products', [product]],
    ['done', { finish: true }],
  ]
  vi.stubGlobal(
    'fetch',
    async () =>
      new Response(
        frames
          .map(([event, data]) => 'event:' + event + '\ndata:' + JSON.stringify(data) + '\n\n')
          .join(''),
        { headers: { 'content-type': 'text/event-stream' } },
      ),
  )
  wrapper = mount(AiPanel, { global: { plugins: [pinia, router] } })
  await flushPromises()
  expect(wrapper.text()).toContain('送礼推荐')
  const ai = useAiStore()
  await ai.ask('推荐礼品')
  await flushPromises()
  expect(ai.visible).toBe(true)
  expect(wrapper.text()).toContain('本地本草 RAG 引擎')
  expect(wrapper.get('.md strong').text()).toBe('推荐')
  expect(wrapper.get('.recommend').text()).toContain('艾灸仪')
  await wrapper.get('.recommend button').trigger('click')
  await flushPromises()
  expect(calls).toContain('/cart/add')
  expect(useCartStore().count).toBe(1)
  ai.newSession()
  expect(ai.current.messages).toHaveLength(0)
  ai.select(1)
  expect(ai.current.messages[1].products).toEqual([product])
  ai.clear()
  expect(localStorage.getItem('tcm_ai_8')).toBeNull()
})
it('按订单明细禁用已评价商品，未评商品仍可评价', async () => {
  const details = [
    { id: 1, goodsId: 7, reviewed: true },
    { id: 2, goodsId: 8, reviewed: false },
  ]
  const router = pageRouter(Orders)
  http.defaults.adapter = async (config) => ({
    config, status: 200, data: { code: 200, data: [{ id: 1, status: 3, details }] },
  })
  wrapper = mount(Orders, { global: { plugins: [createPinia(), router] } })
  await flushPromises()
  const buttons = wrapper.findAll('.line button')
  expect(buttons.map((b) => b.text())).toEqual(['已评价', '评价商品'])
  expect(buttons.map((b) => b.element.disabled)).toEqual([true, false])
})

it.each([AdminGoods, AdminPurchase, AdminReview])('后台 $__name 搜索最多输入 100 字符', async (view) => {
  const router = pageRouter(view)
  http.defaults.adapter = async (config) => ({
    config, status: 200, data: { code: 200, data: config.url === '/goods/category/list' ? [] : { list: [], total: 0 } },
  })
  wrapper = mount(view, { global: { plugins: [createPinia(), router] } })
  await flushPromises()
  expect(wrapper.get('form.toolbar input').element.maxLength).toBe(100)
})

it('编辑商品只读库存且不提交库存快照', async () => {
  const row = { id: 1, categoryId: 3, name: '陈皮', price: 30, stock: 10, status: 1 }
  let payload
  http.defaults.adapter = async (config) => {
    if (config.url === '/admin/goods/update') payload = JSON.parse(config.data)
    const data = config.url === '/goods/category/list' ? [] : { list: [row], total: 1 }
    return { config, status: 200, data: { code: 200, data } }
  }
  wrapper = mount(AdminGoods, {
    global: { plugins: [createPinia()], stubs: { ElSelect: true, teleport: true, transition: true } },
  })
  await flushPromises()
  await wrapper.findAll('button').find((b) => b.text() === '编辑').trigger('click')
  await flushPromises()
  expect(wrapper.text()).toContain('补货请使用「采购入库」')
  await wrapper.findAll('button').find((b) => b.text() === '保存商品').trigger('click')
  await flushPromises()
  expect(payload).toMatchObject({ id: 1, name: '陈皮', status: 1 })
  expect(payload).not.toHaveProperty('stock')
})

describe('不同身份的页面入口', () => {
  it.each([
    ['goods_admin', 'goods:manage', '商品管理', '订单管理'],
    ['order_admin', 'order:manage', '订单管理', '商品管理'],
  ])('%s 只能看到授权菜单', async (code, grant, visible, hidden) => {
    const pinia = createPinia()
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div/>' } }],
    })
    await router.push('/admin')
    useUserStore(pinia).setAuth({
      user: { id: 2 },
      roles: [{ code }],
      permissionCodes: ['admin', 'dashboard:view', grant],
      token: 'test',
    })
    wrapper = mount(AdminLayout, { global: { plugins: [pinia, router] } })
    expect(wrapper.text()).toContain('经营看板')
    expect(wrapper.text()).toContain(visible)
    expect(wrapper.text()).not.toContain(hidden)
    expect(wrapper.text()).not.toContain('用户管理')
  })
  it('生产构建可关闭演示账号和快捷登录', async () => {
    vi.stubEnv('VITE_SHOW_DEMO_ACCOUNTS', 'false')
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:pathMatch(.*)*', component: {} }],
    })
    await router.push('/login')
    wrapper = mount(AuthCard, { global: { plugins: [createPinia(), router] } })
    expect(wrapper.find('.demos').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('123456')
    expect(wrapper.findAll('input')).toHaveLength(2)
  })
  it('演示账号仅填入时不直接提交', async () => {
    vi.stubEnv('VITE_SHOW_DEMO_ACCOUNTS', undefined)
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:pathMatch(.*)*', component: {} }],
    })
    await router.push('/login')
    wrapper = mount(AuthCard, { global: { plugins: [createPinia(), router] } })
    const demos = wrapper.findAll('.demos button')
    expect(demos).toHaveLength(4)
    await demos[1].trigger('click')
    const inputs = wrapper.findAll('input')
    expect(inputs[0].element.value).toBe('goodsadmin')
    expect(inputs[1].element.value).toBe('123456')
    expect(router.currentRoute.value.path).toBe('/login')
  })
})
it.each([
  [{ goodsId: 9, quantity: 2 }, '/order/buy-now', 'WECHAT'],
  [{ cartIds: [2, 4] }, '/order/create', 'ALIPAY'],
])('确认地址、下单、刷新角标、模拟支付 %j', async (payload, path, payMethod) => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: {} },
      { path: '/order', component: {} },
    ],
  })
  const pinia = createPinia()
  const calls = []
  const responses = {
    '/address/list': [
      { id: 9, receiverName: '访客' },
      { id: 12, isDefault: 1, receiverName: '测试用户' },
    ],
    [path]: { orderNo: 'ORDER001', totalAmount: 212 },
    '/cart/list': [],
    '/order/pay': { orderNo: 'ORDER001', status: 1 },
  }
  http.defaults.adapter = async (config) => {
    calls.push([config.method, config.url, config.data && JSON.parse(config.data)])
    return { config, status: 200, data: { code: 200, data: responses[config.url] } }
  }
  await router.push('/')
  wrapper = mount(Checkout, {
    attachTo: document.body,
    global: { plugins: [pinia, router], stubs: { teleport: true, transition: true } },
  })
  useUserStore().setAuth({ token: 'test', user: { id: 1 } })
  const cart = useCartStore()
  cart.items = [{ id: 2, quantity: 1 }]
  await wrapper.vm.open(payload, 200)
  await flushPromises()
  expect(wrapper.text()).toContain('测试用户')
  await wrapper.get('textarea').setValue('请妥善包装')
  if (payMethod === 'ALIPAY') await wrapper.get('input[value="ALIPAY"]').setValue()
  const click = async (label) => {
    const button = wrapper.findAll('button').find((b) => b.text().includes(label))
    expect(button).toBeDefined()
    await button.trigger('click')
    await flushPromises()
  }
  await click('提交订单')
  expect(calls).toContainEqual(['post', path, { ...payload, addressId: 12, remark: '请妥善包装' }])
  expect(cart.count).toBe(0)
  expect(wrapper.text()).toContain('¥212.00')
  await click('确认模拟支付')
  expect(calls).toContainEqual(['post', '/order/pay', { orderNo: 'ORDER001', payMethod }])
  expect(router.currentRoute.value.path).toBe('/order')
  expect(wrapper.emitted('paid')[0][0].status).toBe(1)
})
