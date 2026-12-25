<script setup>
import AdminCrud from '../../components/AdminCrud.vue'
import { admin } from '../../api/banner'
const fields = [
  { key: 'title', label: '标题', max: 100 },
  { key: 'image', label: '图片', type: 'image', required: true },
  { key: 'linkUrl', label: '跳转路径', max: 255, placeholder: '/goods?categoryId=1' },
  { key: 'sort', label: '排序', type: 'number', width: 80 },
  { key: 'status', label: '状态', type: 'switch', width: 85 },
]
</script>
<template><AdminCrud :api="admin" label="轮播图" :fields="fields" :defaults="{ type: 1 }" /></template>
