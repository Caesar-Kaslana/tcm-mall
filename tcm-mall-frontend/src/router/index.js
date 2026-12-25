import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store'
import {
  Odometer,
  User,
  UserFilled,
  Lock,
  Grid,
  Goods,
  List,
  Box,
  Picture,
  Bell,
  ChatLineRound,
} from '@element-plus/icons-vue'
const adminViews = import.meta.glob('../views/admin/*.vue')
export const modules = [
  ['Dashboard', '经营看板', Odometer],
  ['Goods', '商品管理', Goods],
  ['Category', '商品分类', Grid],
  ['Purchase', '采购入库', Box],
  ['Order', '订单管理', List],
  ['Review', '评价管理', ChatLineRound],
  ['Banner', '轮播管理', Picture],
  ['Notice', '公告管理', Bell],
  ['User', '用户管理', User],
  ['Role', '角色管理', UserFilled],
  ['Permission', '权限管理', Lock],
].map(([name, title, icon]) => ({
  path: name === 'Dashboard' ? '' : name.toLowerCase(),
  component: adminViews['../views/admin/' + name + '.vue'],
  meta: {
    title,
    icon,
    permission: name === 'Dashboard' ? 'dashboard:view' : name.toLowerCase() + ':manage',
  },
}))
const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      component: () => import('../views/front/Layout.vue'),
      children: [
        { path: '', component: () => import('../views/front/Home.vue') },
        { path: 'goods', component: () => import('../views/front/GoodsList.vue') },
        { path: 'goods/:id(\\d+)', component: () => import('../views/front/GoodsDetail.vue') },
        { path: 'ai', component: () => import('../views/front/AiConsult.vue') },
        { path: 'cart', component: () => import('../views/front/Cart.vue'), meta: { auth: true } },
        { path: 'user', component: () => import('../views/front/UserCenter.vue'), meta: { auth: true } },
        { path: 'order', component: () => import('../views/front/Order.vue'), meta: { auth: true } },
      ],
    },
    { path: '/login', component: () => import('../views/front/Login.vue') },
    { path: '/register', component: () => import('../views/front/Register.vue') },
    {
      path: '/admin',
      component: () => import('../views/admin/Layout.vue'),
      meta: { admin: true, auth: true },
      children: modules,
    },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})
export function guard(to) {
  const auth = useUserStore()
  if (to.meta.auth && !auth.isLoggedIn) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.admin && (!auth.hasAdminAccess || !auth.hasPermission(to.meta.permission))) {
    if (auth.hasAdminAccess && (to.path === '/admin' || to.path === '/admin/')) {
      const first = modules.find((m) => m.path && auth.hasPermission(m.meta.permission))
      if (first) return '/admin/' + first.path
    }
    ElMessage.warning('无权限访问该管理模块')
    return '/'
  }
}
router.beforeEach(guard)
export default router
