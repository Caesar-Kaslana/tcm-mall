<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, ShoppingCart, ArrowDown, User } from '@element-plus/icons-vue'
import { useActions } from '../../utils/actions'
import { imagePath } from '../../utils/mall'
import AiFloat from '../../components/AiFloat.vue'
import Brand from '../../components/Brand.vue'
const { auth, cart, ai, signOut } = useActions()
const route = useRoute(),
  router = useRouter(),
  keyword = ref('')
watch(
  () => route.fullPath,
  () => {
    keyword.value = route.query.keyword || ''
    ai.visible = false
  },
  { immediate: true },
)
watch(
  () => auth.token,
  () => cart.refresh(),
  { immediate: true },
)
function search() {
  router.push({ path: '/goods', query: { keyword: keyword.value.trim() || undefined } })
}
</script>
<template>
  <header>
    <div class="wrap between bar">
      <Brand />
      <nav class="row">
        <router-link to="/">首页</router-link>
        <router-link to="/goods" :class="{ active: route.path.startsWith('/goods') }">
          本草馆
        </router-link>
        <router-link to="/ai">AI 本草问诊</router-link>
        <router-link to="/cart">
          <el-badge :value="cart.count" :hidden="!cart.count" :max="99">
            <el-icon><ShoppingCart /></el-icon>
            购物车
          </el-badge>
        </router-link>
        <router-link to="/order">我的订单</router-link>
      </nav>
      <form class="row search" @submit.prevent="search">
        <input v-model="keyword" placeholder="搜索药材、功效" maxlength="100" aria-label="搜索商品" />
        <button aria-label="搜索">
          <el-icon><Search /></el-icon>
        </button>
      </form>
      <el-dropdown v-if="auth.isLoggedIn" trigger="click">
        <button class="row account">
          <el-avatar
            :size="32"
            :src="auth.user.avatar ? imagePath(auth.user.avatar) : ''"
            :icon="User"
          />
          <span>{{ auth.user.nickname || auth.user.username }}</span>
          <el-icon><ArrowDown /></el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item @click="router.push('/user')">个人中心</el-dropdown-item>
            <el-dropdown-item v-if="auth.hasAdminAccess" @click="router.push('/admin')">
              进入管理后台
            </el-dropdown-item>
            <el-dropdown-item divided @click="signOut">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      <router-link v-else class="login" :to="{ path: '/login', query: { redirect: route.fullPath } }">
        登录
      </router-link>
    </div>
  </header>
  <main class="wrap">
    <router-view v-slot="{ Component }"><component :is="Component" :key="route.path" /></router-view>
  </main>
  <template v-if="route.path !== '/ai'">
    <AiFloat />
    <footer>
      <div class="wrap">
        <div class="between wrapline">
          <Brand />
          <span>满 ¥199 包邮　·　未满收取 ¥12 运费</span>
          <span>物流追踪　 /　 售后退款　 /　 AI 选购咨询</span>
        </div>
        <p>
          本草济世，汇集道地药材、日常茶饮与养生器材。商品与 AI
          内容仅供参考，不能替代医师诊断和治疗，具体用药请咨询专业医师。
        </p>
      </div>
    </footer>
  </template>
</template>
<style scoped>
header {
  background: var(--tcm-surface);
  border-bottom: 1px solid var(--tcm-border);
  color: var(--tcm-primary);
}
.bar {
  height: 82px;
}
.bar nav {
  gap: clamp(16px, 2.3vw, 36px);
  color: var(--tcm-ink);
  white-space: nowrap;
}
nav a {
  position: relative;
  padding: 12px 0;
}
nav a.router-link-exact-active,
nav a.active {
  color: var(--tcm-primary);
  font-weight: 600;
}
nav .router-link-exact-active:after,
nav .active:after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 20%;
  right: 20%;
  height: 3px;
  background: var(--tcm-primary);
  border-radius: 4px;
}
.search {
  border-radius: 32px;
  background: var(--tcm-bg);
  padding: 6px 15px;
  max-width: 220px;
  flex: 1;
}
.search input {
  border: 0;
  background: none;
  outline: none;
  width: 100%;
  min-width: 0;
  color: inherit;
  font: inherit;
  font-size: 14px;
}
.search:focus-within {
  box-shadow: 0 0 0 1px var(--tcm-primary);
}
.account {
  gap: 6px;
}
.account > span:nth-child(2) {
  max-width: 86px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.login {
  padding: 6px 20px;
  border: 1px solid var(--tcm-primary);
  border-radius: 30px;
}
footer {
  padding: 38px 0;
  background: var(--tcm-sidebar);
  color: #f2eddf;
  font-size: 14px;
}
footer p {
  border-top: 1px solid #ffffff25;
  margin-top: 24px;
  padding-top: 20px;
  font-size: 13px;
  color: #bdc9c0;
}
@media (max-width: 1020px) {
  .bar {
    height: auto;
    padding-top: 14px;
    flex-wrap: wrap;
  }
  .bar nav {
    order: 5;
    flex-basis: 100%;
    justify-content: space-between;
    font-size: 14px;
    overflow: auto;
    padding: 0 1px 6px;
  }
  .search {
    max-width: 330px;
  }
}
@media (max-width: 600px) {
  .account > span:nth-child(2),
  .account > .el-icon {
    display: none;
  }
  .bar nav {
    font-size: 13px;
    gap: 10px;
  }
  .login {
    padding: 4px 10px;
  }
  .search {
    padding: 4px 10px;
  }
  .search input {
    font-size: 12px;
  }
  footer .between {
    align-items: start;
    flex-direction: column;
  }
}
</style>
