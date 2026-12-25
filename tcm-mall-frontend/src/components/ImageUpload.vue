<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadImage } from '../api/upload'
import { imagePath } from '../utils/mall'
const value = defineModel({ type: String, default: '' })
const loading = ref(false),
  picker = ref()
async function upload(e) {
  const file = e.target.files[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 5242880 || !/(png|jpe?g|gif|webp)$/i.test(file.name))
    return ElMessage.warning('请上传 5MB 以内的 JPG、PNG、GIF 或 WebP 图片')
  loading.value = true
  try {
    value.value = (await uploadImage(file)).url
  } finally {
    loading.value = false
  }
}
</script>
<template>
  <div class="row wrapline">
    <img v-if="value" :src="imagePath(value)" class="thumb" alt="图片预览" />
    <input
      ref="picker"
      type="file"
      hidden
      accept="image/png,image/jpeg,image/gif,image/webp"
      @change="upload"
    />
    <el-button :loading="loading" @click="picker.click()">上传本地图片</el-button>
    <el-button v-if="value" link @click="value = ''">移除</el-button>
    <small>不超过 5 MB</small>
  </div>
</template>
