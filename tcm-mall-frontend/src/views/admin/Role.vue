<script setup>
import { ref } from 'vue'
import AdminCrud from '../../components/AdminCrud.vue'
import { roles, permissions, rolePermissions, assignPermission } from '../../api/user'
import { permissionTree } from '../../utils/admin'
import { useUserStore } from '../../store'
import { ElMessage } from 'element-plus'
const auth = useUserStore(),
  show = ref(false),
  tree = ref(),
  nodes = ref([]),
  checked = ref([]),
  role = ref({}),
  busy = ref(false)
const fields = [
  { key: 'name', label: '角色名称', required: true },
  { key: 'code', label: '角色编码', required: true },
  { key: 'description', label: '角色说明', type: 'textarea', max: 255 },
  { key: 'status', label: '状态', type: 'switch' },
]
async function open(row) {
  const [all, assigned] = await Promise.all([permissions.list(), rolePermissions(row.id)])
  role.value = row
  nodes.value = permissionTree(all)
  checked.value = assigned.map((p) => p.id)
  show.value = true
}
async function save() {
  busy.value = true
  try {
    await assignPermission(role.value.id, tree.value.getCheckedKeys())
    show.value = false
    ElMessage.success('权限已保存，请相关用户重新登录')
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <AdminCrud :api="roles" label="角色" :fields="fields">
    <template #actions="{ row }">
      <el-button v-if="auth.hasPermission('permission:manage')" link type="primary" @click="open(row)">
        分配权限
      </el-button>
    </template>
  </AdminCrud>
  <el-dialog v-model="show" width="480px" destroy-on-close :title="'分配权限 · ' + role.name">
    <el-tree
      ref="tree"
      node-key="id"
      :data="nodes"
      :default-checked-keys="checked"
      show-checkbox
      check-strictly
      default-expand-all
      :props="{ label: 'name' }"
    >
      <template #default="{ data }">
        {{ data.name }}　
        <small>{{ data.code }}</small>
      </template>
    </el-tree>
    <template #footer>
      <el-button type="primary" :loading="busy" @click="save">保存权限</el-button>
    </template>
  </el-dialog>
</template>
