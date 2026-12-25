<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import ImageUpload from './ImageUpload.vue'
import { confirmAction } from '../utils/actions'
import { imagePath } from '../utils/mall'
const props = defineProps({ api: Object, label: String, fields: Array, defaults: Object })
const rows = ref([]),
  form = ref({}),
  show = ref(false),
  busy = ref(false)
const options = (field) =>
  field.type === 'parent'
    ? [{ id: 0, name: '无上级' }, ...rows.value.filter((r) => r.id !== form.value.id)]
    : field.options
async function load() {
  rows.value = await props.api.list()
}
onMounted(load)
function edit(row) {
  form.value = row ? { ...row } : { status: 1, sort: 0, parentId: 0, ...props.defaults }
  show.value = true
}
async function save() {
  const missing = props.fields.find((f) => f.required && !String(form.value[f.key] ?? '').trim())
  if (missing) return ElMessage.warning('请填写' + missing.label)
  busy.value = true
  try {
    const data = Object.fromEntries(props.fields.map((f) => [f.key, form.value[f.key]]))
    if (form.value.id) await props.api.update({ ...data, id: form.value.id })
    else await props.api.add(data)
    show.value = false
    ElMessage.success('保存成功')
    await load()
  } finally {
    busy.value = false
  }
}
async function remove(row) {
  if (!(await confirmAction('确定删除「' + (row.name || row.title || row.id) + '」？'))) return
  await props.api.remove(row.id)
  await load()
}
</script>
<template>
  <div class="panel stack">
    <div class="between">
      <small>共 {{ rows.length }} 条记录</small>
      <el-button type="primary" @click="edit()">＋ 新增{{ label }}</el-button>
    </div>
    <el-table :data="rows" row-key="id">
      <el-table-column prop="id" label="ID" width="65" />
      <el-table-column
        v-for="f in fields.filter((f) => !f.hidden)"
        :key="f.key"
        :label="f.label"
        :min-width="f.width || 130"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          <img v-if="f.type === 'image'" :src="imagePath(row[f.key])" class="thumb" alt="" />
          <span v-else-if="f.type === 'switch'" :class="row[f.key] ? 'green' : 'danger'">
            {{ row[f.key] ? '启用' : '停用' }}
          </span>
          <span v-else-if="f.type === 'parent' || f.options">
            {{ options(f).find((o) => o.id === row[f.key])?.name || '—' }}
          </span>
          <span v-else>{{ row[f.key] }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" :width="$slots.actions ? 205 : 116">
        <template #default="{ row }">
          <div class="row wrapline">
            <slot name="actions" :row="row" />
            <el-button link type="primary" @click="edit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog
      v-model="show"
      width="550px"
      :title="(form.id ? '编辑' : '新增') + label"
      destroy-on-close
    >
      <el-form label-width="85px" @submit.prevent="save">
        <el-form-item v-for="f in fields" :key="f.key" :label="f.label" :required="f.required">
          <ImageUpload v-if="f.type === 'image'" v-model="form[f.key]" />
          <el-select v-else-if="f.type === 'parent' || f.options" v-model="form[f.key]">
            <el-option v-for="opt in options(f)" :key="opt.id" :label="opt.name" :value="opt.id" />
          </el-select>
          <el-switch
            v-else-if="f.type === 'switch'"
            v-model="form[f.key]"
            :active-value="1"
            :inactive-value="0"
          />
          <el-input-number v-else-if="f.type === 'number'" v-model="form[f.key]" :precision="0" />
          <el-input
            v-else
            v-model.trim="form[f.key]"
            :type="f.type || 'text'"
            :rows="6"
            :maxlength="f.max || 50"
            :placeholder="f.placeholder"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :loading="busy" @click="save">保存{{ label }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>
