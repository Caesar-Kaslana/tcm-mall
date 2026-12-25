<script setup>
import AdminCrud from '../../components/AdminCrud.vue'
import { permissions } from '../../api/user'
const fields = [
  { key: 'name', label: '权限名称', required: true },
  { key: 'code', label: '权限码', required: true },
  { key: 'parentId', label: '上级权限', type: 'parent' },
  { key: 'url', label: '路径', max: 100 },
  {
    key: 'type',
    label: '类型',
    options: [
      { id: 1, name: '菜单' },
      { id: 2, name: '按钮' },
    ],
  },
  { key: 'icon', label: '图标', hidden: true },
  { key: 'sort', label: '排序', type: 'number', width: 80 },
  { key: 'status', label: '状态', type: 'switch', width: 85 },
]
</script>
<template>
  <AdminCrud :api="permissions" label="权限" :fields="fields" :defaults="{ type: 1 }" />
</template>
