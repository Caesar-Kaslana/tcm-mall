<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '../api/address'
const show = ref(false),
  form = ref({}),
  busy = ref(false)
const emit = defineEmits(['saved'])
function open(row) {
  form.value = row ? { ...row } : { isDefault: 0 }
  show.value = true
}
async function save() {
  const a = form.value
  if (!a.receiverName || !a.receiverPhone || !a.detailAddress)
    return ElMessage.warning('请填写收货人、电话和详细地址')
  busy.value = true
  try {
    const saved = await (a.id ? api.update(a) : api.add(a))
    show.value = false
    emit('saved', saved)
  } finally {
    busy.value = false
  }
}
defineExpose({ open })
</script>
<template>
  <el-dialog v-model="show" append-to-body width="520px" :title="form.id ? '编辑地址' : '新增收货地址'">
    <form class="stack" @submit.prevent="save">
      <el-input v-model.trim="form.receiverName" maxlength="50" placeholder="收货人 *" />
      <el-input v-model.trim="form.receiverPhone" maxlength="20" placeholder="联系电话 *" />
      <div class="row">
        <el-input v-model.trim="form.province" maxlength="50" placeholder="省份" />
        <el-input v-model.trim="form.city" maxlength="50" placeholder="城市" />
        <el-input v-model.trim="form.district" maxlength="50" placeholder="区县" />
      </div>
      <el-input
        type="textarea"
        v-model.trim="form.detailAddress"
        maxlength="255"
        placeholder="详细地址（街道、楼栋、门牌号） *"
      />
      <el-checkbox v-model="form.isDefault" :true-value="1" :false-value="0">设为默认地址</el-checkbox>
      <el-button type="primary" :loading="busy" native-type="submit">保存地址</el-button>
    </form>
  </el-dialog>
</template>
