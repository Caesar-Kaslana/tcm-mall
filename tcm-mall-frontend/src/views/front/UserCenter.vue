<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../store'
import { info, updateProfile, changePassword } from '../../api/user'
import * as addresses from '../../api/address'
import * as favorites from '../../api/favorite'
import { myReviews } from '../../api/review'
import { addressText } from '../../utils/mall'
import { confirmAction } from '../../utils/actions'
import AddressEditor from '../../components/AddressEditor.vue'
import GoodsCard from '../../components/GoodsCard.vue'
import ImageUpload from '../../components/ImageUpload.vue'
import ReviewList from '../../components/ReviewList.vue'
const auth = useUserStore(),
  router = useRouter()
const active = ref(0),
  profile = ref({ ...auth.user }),
  password = ref({}),
  editor = ref(),
  rows = ref([]),
  busy = ref(false)
const tabs = ['个人资料', '修改密码', '收货地址', '我的收藏', '我的评价']
async function load() {
  const tab = active.value
  rows.value = []
  if (tab === 0) {
    auth.user = await info()
    profile.value = { ...auth.user }
  } else if (tab >= 2) {
    const data = await [addresses.list, favorites.list, myReviews][tab - 2]()
    if (tab === active.value) rows.value = data
  }
}
watch(active, load)
onMounted(load)
async function save() {
  busy.value = true
  try {
    if (active.value === 0) {
      const { nickname, phone, email, avatar } = profile.value
      await updateProfile({ nickname, phone, email, avatar })
      await load()
      ElMessage.success('已保存个人资料')
    } else {
      const { oldPassword, newPassword, repeat } = password.value
      if (
        !oldPassword ||
        !newPassword?.trim() ||
        newPassword.length < 6 ||
        new TextEncoder().encode(newPassword).length > 72
      )
        return ElMessage.warning('请填写原密码，新密码至少 6 位且不超过 72 字节')
      if (newPassword !== repeat) return ElMessage.warning('两次新密码不一致')
      await changePassword({ oldPassword, newPassword })
      auth.clear()
      ElMessage.success('密码已修改，请重新登录')
      await router.replace('/login')
    }
  } finally {
    busy.value = false
  }
}
async function change(id, remove) {
  if (remove && !(await confirmAction('删除该收货地址？'))) return
  await (remove ? addresses.remove(id) : addresses.setDefault(id))
  await load()
}
async function unfavorite(id) {
  await favorites.toggle(id)
  await load()
}
</script>
<template>
  <div class="page stack">
    <h1>个人中心</h1>
    <div class="row wrapline">
      <button
        v-for="(t, i) in tabs"
        :key="i"
        class="chip"
        :class="{ active: i === active }"
        @click="active = i"
      >
        {{ t }}
      </button>
    </div>
    <div class="panel" v-if="active < 2">
      <form class="stack" @submit.prevent="save">
        <template v-if="active === 0">
          <ImageUpload v-model="profile.avatar" />
          <label>
            账号
            <el-input :model-value="profile.username" disabled />
          </label>
          <label>
            昵称
            <el-input maxlength="50" v-model.trim="profile.nickname" />
          </label>
          <label>
            手机号
            <el-input maxlength="20" v-model.trim="profile.phone" />
          </label>
          <label>
            电子邮箱
            <el-input type="email" maxlength="100" v-model.trim="profile.email" />
          </label>
        </template>
        <template v-else>
          <label
            v-for="(label, key) in {
              oldPassword: '原密码',
              newPassword: '新密码',
              repeat: '确认新密码',
            }"
            :key="key"
          >
            {{ label }}
            <el-input v-model="password[key]" type="password" show-password maxlength="72" />
          </label>
        </template>
        <el-button type="primary" :loading="busy" native-type="submit">
          {{ active ? '确认修改密码' : '保存资料' }}
        </el-button>
      </form>
    </div>
    <div class="panel" v-if="active === 2">
      <el-button type="primary" @click="editor.open()">新增地址</el-button>
      <div class="line between wrapline" v-for="a in rows" :key="a.id">
        <div>
          <b>{{ a.receiverName }}　{{ a.receiverPhone }}</b>
          　
          <span class="tag" v-if="a.isDefault">默认</span>
          <p class="prose">{{ addressText(a) }}</p>
        </div>
        <div class="row">
          <el-button v-if="!a.isDefault" link @click="change(a.id, false)">设为默认</el-button>
          <el-button link type="primary" @click="editor.open(a)">编辑</el-button>
          <el-button link type="danger" @click="change(a.id, true)">删除</el-button>
        </div>
      </div>
      <AddressEditor ref="editor" @saved="load" />
    </div>
    <div class="grid" v-if="active === 3">
      <GoodsCard v-for="item in rows" :key="item.id" :item="item">
        <el-button text @click="unfavorite(item.id)">取消收藏</el-button>
      </GoodsCard>
    </div>
    <el-empty v-if="[2, 3].includes(active) && !rows.length" description="暂无记录" />
    <div class="panel" v-if="active === 4"><ReviewList :items="rows" mine /></div>
  </div>
</template>
<style scoped>
form {
  max-width: 510px;
  margin: 18px auto;
}
.el-input {
  margin-top: 5px;
}
</style>
