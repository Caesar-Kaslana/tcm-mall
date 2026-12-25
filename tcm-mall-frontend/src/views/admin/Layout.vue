<script setup>
import { computed, ref } from 'vue'
import { modules } from '../../router'
import { useActions } from '../../utils/actions'
import Brand from '../../components/Brand.vue'
import { Menu, Back } from '@element-plus/icons-vue'
const { auth, signOut } = useActions(),
  open = ref(false)
const menu = computed(() => modules.filter((m) => auth.hasPermission(m.meta.permission)))
</script>
<template>
  <div class="admin">
    <div v-if="open" class="shade" @click="open = false" />
    <aside :class="{ open }">
      <Brand />
      <small>商 城 管 理 系 统</small>
      <nav>
        <router-link
          v-for="m in menu"
          :key="m.path"
          :to="m.path ? '/admin/' + m.path : '/admin'"
          class="row"
          @click="open = false"
        >
          <el-icon><component :is="m.meta.icon" /></el-icon>
          {{ m.meta.title }}
        </router-link>
      </nav>
      <router-link class="row" to="/">
        <el-icon><Back /></el-icon>
        返回商城
      </router-link>
    </aside>
    <main>
      <header class="between wrapline">
        <div class="row">
          <button class="toggle" aria-label="管理菜单" @click="open = true">
            <el-icon><Menu /></el-icon>
          </button>
          <small>管理后台　/</small>
          {{ $route.meta.title }}
        </div>
        <div class="row wrapline">
          <span class="tag" v-for="r in auth.roles" :key="r.id">{{ r.name }}</span>
          <b>{{ auth.user?.username }}</b>
          <button class="muted" @click="signOut">退出</button>
        </div>
      </header>
      <div class="workspace stack">
        <h1>{{ $route.meta.title }}</h1>
        <router-view />
      </div>
    </main>
  </div>
</template>
<style scoped>
aside {
  position: fixed;
  inset: 0 auto 0 0;
  z-index: 40;
  background: var(--tcm-sidebar);
  width: 222px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 25px 16px;
  color: #f7ecd8;
  overflow: auto;
}
aside small {
  color: #c4ac82;
  text-align: center;
}
aside .brand {
  justify-content: center;
}
nav {
  margin: 12px 0;
  flex: 1;
}
aside a:not(.brand) {
  color: #c8d3c9;
  padding: 10px 20px;
  border-radius: 9px;
  margin-bottom: 4px;
  font-size: 15px;
}
aside a.router-link-exact-active,
aside a:not(.brand):hover {
  color: white;
  background: #355943;
}
aside .el-icon {
  color: #d8bb8d;
  font-size: 18px;
}
main {
  margin-left: 222px;
}
header {
  padding: 17px 3%;
  background: var(--tcm-surface);
  border-bottom: 1px solid var(--tcm-border);
}
.workspace {
  padding: 26px 3% 54px;
  max-width: 1680px;
  margin: auto;
}
.workspace h1 {
  font-size: 26px;
}
.toggle {
  display: none;
}
@media (max-width: 940px) {
  .toggle {
    display: block;
  }
  aside {
    display: none;
  }
  aside.open {
    display: flex;
  }
  .shade {
    position: fixed;
    inset: 0;
    z-index: 39;
    background: #17241f66;
  }
  main {
    margin: 0;
  }
}
</style>
