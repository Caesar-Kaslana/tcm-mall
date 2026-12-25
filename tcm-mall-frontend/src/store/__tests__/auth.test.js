import { it, describe, expect, beforeEach, vi } from 'vitest'
import { Window } from 'happy-dom'
import { setActivePinia, createPinia } from 'pinia'
import { useUserStore, useCartStore, useAiStore } from '../index'
import router, { guard, modules } from '../../router'
import http from '../../utils/request'
import { permissionTree } from '../../utils/admin'
import { ElMessage } from 'element-plus'
const session = {
  user: { id: 10, username: 'goodsadmin' },
  roles: [{ code: 'goodsadmin' }],
  permissions: [{ id: 2 }],
  permissionCodes: ['admin', 'dashboard:view', 'goods:manage'],
  token: 'demo',
}
beforeEach(() => {
  vi.stubGlobal('localStorage', new Window().localStorage)
  setActivePinia(createPinia())
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
})
describe('认证与 RBAC', () => {
  it('孤立权限保留在顶层，子权限不受输入顺序影响', () => {
    const tree = permissionTree([{ id: 3, parentId: 2 }, { id: 1, parentId: 0 }, { id: 2, parentId: 99 }])
    expect(tree.map((p) => p.id)).toEqual([1, 2])
    expect(tree[1].children.map((p) => p.id)).toEqual([3])
  })
  it('登录、刷新恢复、资料同步、退出', () => {
    const store = useUserStore()
    expect(store.isLoggedIn).toBe(false)
    store.setAuth(session)
    expect(JSON.parse(localStorage.getItem('tcm_auth'))).toEqual(session)
    setActivePinia(createPinia())
    const restored = useUserStore()
    expect(restored.isLoggedIn).toBe(true)
    expect(restored.user.username).toBe('goodsadmin')
    restored.user = { ...restored.user, nickname: '新昵称' }
    expect(JSON.parse(localStorage.getItem('tcm_auth')).user.nickname).toBe('新昵称')
    restored.clear()
    expect(localStorage.getItem('tcm_auth')).toBeNull()
    expect(restored.hasAdminAccess).toBe(false)
  })
  it('错误缓存与缺失 token 不会恢复登录', () => {
    localStorage.setItem('tcm_auth', '{')
    const auth = useUserStore()
    auth.user = session.user
    expect(auth.isLoggedIn).toBe(false)
    expect(guard(router.resolve('/cart'))).toEqual({ path: '/login', query: { redirect: '/cart' } })
  })
  it('后台入口不授予所有权限，直接访问也要校验', () => {
    const auth = useUserStore()
    auth.setAuth(session)
    expect(auth.hasAdminAccess).toBe(true)
    expect(auth.hasPermission('goods:manage')).toBe(true)
    expect(auth.hasPermission('order:manage')).toBe(false)
    expect(guard(router.resolve('/admin/goods'))).toBeUndefined()
    expect(guard(router.resolve('/admin/order'))).toBe('/')
    expect(guard(router.resolve('/admin/user'))).toBe('/')
    expect(modules.every((m) => m.meta.permission && m.component)).toBe(true)
  })
  it.each([
    ['admin', [], true, true],
    ['ROLE_ADMIN', [], true, true],
    ['user', [], false, false],
    ['orderadmin', ['dashboard:view', 'order:manage'], false, true],
    ['staff', ['admin'], true, false],
    ['user', ['order:manage'], false, true],
  ])('%s 的角色与权限码', (code, permissionCodes, access, order) => {
    const auth = useUserStore()
    auth.setAuth({ ...session, roles: [{ code }], permissionCodes })
    expect(auth.isSuperAdmin).toBe(['admin', 'ROLE_ADMIN'].includes(code))
    expect(auth.hasAdminAccess).toBe(access)
    expect(auth.hasPermission('order:manage')).toBe(order)
    expect(guard(router.resolve('/admin/order'))).toBe(access && order ? undefined : '/')
  })
  it.each([
    [['dashboard:view'], '/'],
    [['admin'], '/'],
    [['admin', 'dashboard:view'], undefined],
    [['admin', 'order:manage', 'goods:manage'], '/admin/goods'],
    [['admin', 'order:manage'], '/admin/order'],
  ])('后台入口按菜单顺序选择首个授权模块 %j', (permissionCodes, target) => {
    useUserStore().setAuth({ ...session, permissionCodes })
    for (const path of ['/admin', '/admin/']) expect(guard(router.resolve(path))).toBe(target)
    if (target?.startsWith('/admin/')) expect(guard(router.resolve(target))).toBeUndefined()
  })
  it('401 清空登录并保存原地址，403 只提示权限不足', async () => {
    const auth = useUserStore()
    auth.setAuth(session)
    const error = vi.spyOn(ElMessage, 'error').mockImplementation(() => {})
    const redirect = vi.spyOn(router, 'replace').mockResolvedValue()
    const request = (status) =>
      http.get('/admin/order/list', {
        adapter: async (config) => ({ config, status, data: { code: status, message: '拒绝访问' } }),
      })
    await expect(request(403)).rejects.toMatchObject({ code: 403 })
    expect(error).toHaveBeenCalledWith(
      expect.objectContaining({ message: expect.stringContaining('无权限') }),
    )
    expect(auth.isLoggedIn).toBe(true)
    expect(redirect).not.toHaveBeenCalled()
    await expect(request(401)).rejects.toMatchObject({ code: 401 })
    expect(auth.isLoggedIn).toBe(false)
    expect(redirect).toHaveBeenCalledWith({
      path: '/login',
      query: { redirect: router.currentRoute.value.fullPath },
    })
  })
  it('请求携带令牌，CSV 不经 JSON 解包', async () => {
    useUserStore().setAuth(session)
    const data = new Blob(['A,B'], { type: 'text/csv' })
    const result = await http.get('/admin/order/export', {
      responseType: 'blob',
      adapter: async (config) => {
        expect(config.headers.Authorization).toBe('Bearer demo')
        return { config, status: 200, data }
      },
    })
    expect(await result.text()).toBe('A,B')
  })
  it('购物车数量按件汇总，退出清空，AI 会话隔离', () => {
    const auth = useUserStore()
    auth.setAuth(session)
    const cart = useCartStore(),
      ai = useAiStore()
    cart.items = [{ quantity: 2 }, { quantity: 3 }]
    ai.current.messages.push({ role: 'user', content: 'test' })
    ai.newSession()
    expect(cart.count).toBe(5)
    auth.clear()
    expect(cart.count).toBe(0)
    expect(ai.sessions).toHaveLength(1)
    auth.setAuth(session)
    expect(ai.sessions).toHaveLength(2)
  })
})
