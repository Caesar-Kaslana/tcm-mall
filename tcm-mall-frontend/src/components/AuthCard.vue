<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import Brand from './Brand.vue'
import { login, register } from '../api/user'
import { useUserStore } from '../store'
const props = defineProps({ registering: Boolean })
const route = useRoute(),
  router = useRouter(),
  auth = useUserStore()
const form = reactive({ username: String(route.query.username || ''), password: '' }),
  repeat = ref(''),
  busy = ref(false),
  direct = ref(false)
const demo = import.meta.env.VITE_SHOW_DEMO_ACCOUNTS !== 'false'
  ? {
      password: '123456',
      accounts: {
        admin: '系统管理员',
        goodsadmin: '商品管理员',
        orderadmin: '订单管理员',
        user: '普通用户',
      },
    }
  : null
function fill(username) {
  Object.assign(form, { username, password: demo.password })
  if (direct.value) submit()
}
async function submit() {
  if (busy.value) return
  if (!form.username || /\s/.test(form.username) || !form.password)
    return ElMessage.warning('请输入有效用户名和密码')
  busy.value = true
  try {
    if (props.registering) {
      if (
        form.username.length < 2 ||
        form.password.length < 6 ||
        new TextEncoder().encode(form.password).length > 72
      )
        return ElMessage.warning('用户名至少 2 位，密码至少 6 位且不超过 72 字节')
      if (repeat.value !== form.password) return ElMessage.warning('两次输入密码不一致')
      await register(form)
      ElMessage.success('注册成功，请登录')
      await router.replace({ path: '/login', query: { ...route.query, username: form.username } })
    } else {
      auth.setAuth(await login(form))
      const target = route.query.redirect
      const safe = typeof target === 'string' && /^\/(?![\/\\])/.test(target)
      await router.replace(safe ? target : auth.hasAdminAccess ? '/admin' : '/')
    }
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <div class="auth">
    <div class="shell">
      <section>
        <Brand />
        <div>
          <h1>
            本草有时
            <br />
            养生有道
          </h1>
          <p>精选山川草木，伴你四季日常。</p>
        </div>
      </section>
      <form class="stack" @submit.prevent="submit">
        <div class="between">
          <h2>{{ registering ? '注册账号' : '欢迎回来' }}</h2>
          <router-link class="link" to="/">回到首页</router-link>
        </div>
        <label>
          用户名
          <el-input
            v-model.trim="form.username"
            placeholder="请输入用户名"
            autocomplete="username"
            maxlength="50"
            size="large"
          />
        </label>
        <label>
          密码
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :autocomplete="registering ? 'new-password' : 'current-password'"
            placeholder="请输入密码"
            maxlength="72"
            size="large"
          />
        </label>
        <label v-if="registering">
          确认密码
          <el-input
            v-model="repeat"
            type="password"
            show-password
            autocomplete="new-password"
            size="large"
          />
        </label>
        <el-button native-type="submit" type="primary" size="large" :loading="busy">
          {{ registering ? '创建账号' : '登 录' }}
        </el-button>
        <router-link
          class="link"
          :to="{ path: registering ? '/login' : '/register', query: route.query }"
        >
          {{ registering ? '已有账号，去登录' : '新用户注册 →' }}
        </router-link>
        <div v-if="!registering && demo">
          <div class="between wrapline">
            <small>演示账号 · 密码 {{ demo.password }}</small>
            <el-checkbox v-model="direct">填入后直接登录</el-checkbox>
          </div>
          <div class="demos">
            <button
              v-for="(name, id) in demo.accounts"
              :key="id"
              type="button"
              :disabled="busy"
              @click="fill(id)"
            >
              {{ name }}
              <b>{{ id }}</b>
            </button>
          </div>
        </div>
      </form>
    </div>
  </div>
</template>
<style scoped>
.auth {
  display: grid;
  place-items: center;
  min-height: 100dvh;
  padding: 24px 4%;
}
.shell {
  display: grid;
  grid-template-columns: 1fr 1fr;
  width: min(100%, 990px);
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 20px 70px #30231318;
  background: var(--tcm-surface);
}
section,
form {
  padding: clamp(24px, 4vw, 56px);
}
section {
  background:
    linear-gradient(#f3eada 8%, #f3eadae0 35%, transparent 72%),
    url(/images/banners/banner-tea.png) 82% bottom/auto 68% no-repeat;
  color: var(--tcm-primary);
}
section h1 {
  font-size: 42px;
  margin: 38px 0 14px;
  letter-spacing: 0.15em;
}
label .el-input {
  margin-top: 5px;
}
.demos {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 9px;
  margin-top: 8px;
}
.demos button {
  padding: 9px;
  border-radius: 10px;
  background: var(--tcm-light);
  font-size: 13px;
}
.demos b {
  display: block;
  color: var(--tcm-primary);
}
@media (max-width: 780px) {
  .shell {
    grid-template-columns: 1fr;
  }
  section {
    background-size: cover;
    background-position: center;
    padding: 22px;
  }
  section div {
    display: none;
  }
}
</style>
