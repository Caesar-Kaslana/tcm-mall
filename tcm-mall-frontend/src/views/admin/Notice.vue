<script setup>
import AdminCrud from '../../components/AdminCrud.vue'
import { admin } from '../../api/notice'
const fields = [
  { key: 'title', label: '标题', required: true, max: 200 },
  { key: 'content', label: '公告正文', type: 'textarea', max: 15000, width: 260 },
  { key: 'sort', label: '排序', type: 'number', width: 80 },
  { key: 'status', label: '状态', type: 'switch', width: 85 },
]
</script>
<template><AdminCrud :api="admin" label="公告" :fields="fields" :defaults="{ type: 1 }" /></template>
