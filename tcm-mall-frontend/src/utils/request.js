import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store'
import router from '../router'
const http = axios.create({ baseURL: '/api', timeout: 30000 })
http.interceptors.request.use((config) => {
  const { token } = useUserStore()
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})
async function unpack(response) {
  const { config, status } = response
  let body = response.data
  if (config.responseType === 'blob' && body instanceof Blob) {
    if (status === 200 && !body.type.includes('json')) return body
    try {
      body = JSON.parse(await body.text())
    } catch {
      body = null
    }
  }
  if (status < 400 && body?.code === 200) return body.data
  const code = body?.code || status
  const store = useUserStore()
  let message = body?.message || '请求失败，请稍后重试'
  if (code === 403) message = '无权限执行此操作 · ' + message
  if (
    code === 401 &&
    config.url !== '/user/login' &&
    (!store.token || config.headers.Authorization === 'Bearer ' + store.token)
  ) {
    store.clear()
    const current = router.currentRoute.value
    if (current.path !== '/login')
      await router.replace({ path: '/login', query: { redirect: current.fullPath } })
  }
  fail(message, code)
}
function fail(message, code) {
  ElMessage.error({ message, grouping: true })
  throw Object.assign(new Error(message), { reported: true, code })
}
http.interceptors.response.use(unpack, (error) =>
  error.response ? unpack(error.response) : fail('无法连接商城服务，请稍后重试'),
)
export default http
