<script setup>
import AdminCrud from '../../components/AdminCrud.vue'
import { adminCategory } from '../../api/goods'
const fields = [
  { key: 'name', label: '分类名称', required: true },
  { key: 'parentId', label: '上级分类', type: 'parent' },
  { key: 'icon', label: '图标', max: 100 },
  { key: 'sort', label: '排序', type: 'number', width: 80 },
  { key: 'status', label: '状态', type: 'switch', width: 85 },
]
</script>
<template>
  <AdminCrud :api="adminCategory" label="商品分类" :fields="fields" :defaults="{ type: 1 }" />
</template>
