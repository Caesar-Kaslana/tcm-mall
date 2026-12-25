import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'
import './styles/theme.css'
import App from './App.vue'
import router from './router'
const app = createApp(App)
app.config.errorHandler = (err) => {
  if (err?.reported) return
  console.error(err)
  ElMessage.error('操作未完成，请重试')
}
app.use(createPinia()).use(router).mount('#app')
