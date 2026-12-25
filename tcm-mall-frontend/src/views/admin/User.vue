<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { users, userRoles, userStatus, roles, assignRole } from '../../api/user'
import { useUserStore } from '../../store'
import { confirmAction } from '../../utils/actions'
const auth = useUserStore(),
  rows = ref([]),
  keyword = ref(''),
  options = ref([]),
  ids = ref([]),
  show = ref(false),
  selected = ref({}),
  busy = ref(false)
async function load() {
  rows.value = await users({ keyword: keyword.value })
}
onMounted(load)
async function toggle(row, status) {
  if (!(await confirmAction('确认' + (status ? '启用' : '禁用') + '账号 ' + row.username + '？'))) return
  await userStatus(row.id, status)
  await load()
}
async function open(row) {
  const assigned = await userRoles(row.id)
  options.value = await roles.list()
  ids.value = assigned.map((r) => r.id)
  selected.value = row
  show.value = true
}
async function save() {
  busy.value = true
  try {
    await assignRole(selected.value.id, ids.value)
    show.value = false
    ElMessage.success('角色已更新，请该用户重新登录')
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <div class="panel stack">
    <form class="toolbar" @submit.prevent="load">
      <el-input v-model.trim="keyword" clearable placeholder="搜索用户名或昵称" />
      <el-button native-type="submit" type="primary">搜索</el-button>
    </form>
    <el-table :data="rows">
      <el-table-column prop="username" label="用户名" min-width="140" />
      <el-table-column prop="nickname" label="昵称" min-width="140" />
      <el-table-column prop="phone" label="电话" min-width="140" />
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column label="启用">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status"
            :active-value="1"
            :inactive-value="0"
            :disabled="auth.user?.id === row.id"
            @change="(v) => toggle(row, v)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110" v-if="auth.hasPermission('role:manage')">
        <template #default="{ row }">
          <el-button link type="primary" @click="open(row)">分配角色</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="show" :title="'分配角色 · ' + selected.username" width="450px">
      <el-checkbox-group v-model="ids">
        <el-checkbox v-for="r in options" :key="r.id" :value="r.id">{{ r.name }}</el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button type="primary" @click="save" :loading="busy">保存角色</el-button>
      </template>
    </el-dialog>
  </div>
</template>
