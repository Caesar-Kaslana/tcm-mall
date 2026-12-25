import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore, useCartStore, useAiStore } from '../store'
import { logout } from '../api/user'
export const confirmAction = (message) =>
  ElMessageBox.confirm(message, '请确认', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消',
  }).then(
    () => true,
    () => false,
  )
export function useActions() {
  const auth = useUserStore(),
    cart = useCartStore(),
    ai = useAiStore(),
    route = useRoute(),
    router = useRouter()
  function authenticated() {
    if (auth.isLoggedIn) return true
    ai.visible = false
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
  }
  async function add(id, quantity = 1) {
    if (authenticated()) await cart.add(id, quantity)
  }
  async function signOut() {
    try {
      await logout()
    } finally {
      auth.clear()
      await router.replace('/login')
    }
  }
  return { auth, cart, ai, authenticated, add, signOut }
}
