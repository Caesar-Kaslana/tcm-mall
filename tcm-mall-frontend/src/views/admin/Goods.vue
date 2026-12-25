<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminGoods, adminCategory, categories, goodsStatus } from '../../api/goods'
import { useUserStore } from '../../store'
import { usePage } from '../../utils/admin'
import { money, imagePath } from '../../utils/mall'
import { confirmAction } from '../../utils/actions'
import ImageUpload from '../../components/ImageUpload.vue'
const auth = useUserStore(),
  filters = ref({}),
  cats = ref([]),
  form = ref({}),
  show = ref(false),
  busy = ref(false)
const { rows, total, page, load, loading } = usePage(adminGoods.list, filters)
const fields = { origin: '产地', spec: '规格', nature: '性味归经', tags: '标签' }
const texts = {
  effect: '中医功效',
  usage: '用法用量',
  contraindication: '用药禁忌',
  description: '商品描述',
}
onMounted(
  async () =>
    (cats.value = await (auth.hasPermission('category:manage') ? adminCategory.list() : categories())),
)
function edit(row) {
  form.value = row ? { ...row } : { status: 1, stock: 0, price: 0 }
  show.value = true
}
async function save() {
  const data = { ...form.value }
  if (data.id) delete data.stock
  if (!data.name || !data.categoryId || data.price == null)
    return ElMessage.warning('请填写名称、分类与价格')
  if (!data.id && data.stock == null) return ElMessage.warning('请填写初始库存')
  busy.value = true
  try {
    await (data.id ? adminGoods.update(data) : adminGoods.add(data))
    show.value = false
    ElMessage.success('商品已保存')
    await load(data.id ? page.value : 1)
  } finally {
    busy.value = false
  }
}
async function toggle(row, v) {
  await goodsStatus(row.id, v)
  await load()
}
async function remove(row) {
  if (!(await confirmAction('确定删除商品「' + row.name + '」？'))) return
  await adminGoods.remove(row.id)
  await load()
}
</script>
<template>
  <div class="panel stack">
    <form class="toolbar" @submit.prevent="load(1)">
      <el-input v-model.trim="filters.keyword" maxlength="100" clearable placeholder="商品名、功效或标签" />
      <el-select v-model="filters.categoryId" clearable placeholder="全部分类">
        <el-option v-for="c in cats" :key="c.id" :value="c.id" :label="c.name" />
      </el-select>
      <el-select v-model="filters.status" clearable placeholder="上架状态">
        <el-option label="在售" :value="1" />
        <el-option label="下架" :value="0" />
      </el-select>
      <el-button native-type="submit">查询</el-button>
      <el-button type="primary" @click="edit()">＋ 新增商品</el-button>
    </form>
    <el-table :data="rows" v-loading="loading">
      <el-table-column label="商品" min-width="250">
        <template #default="{ row }">
          <div class="row">
            <img class="thumb" :src="imagePath(row.cover)" alt="" />
            <div>
              {{ row.name }}
              <br />
              <small>{{ row.spec }}</small>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="分类" prop="categoryName" min-width="100" />
      <el-table-column label="价格" min-width="100">
        <template #default="{ row }">{{ money(row.price) }}</template>
      </el-table-column>
      <el-table-column label="库存" min-width="110">
        <template #default="{ row }">
          <b :class="{ danger: row.stock < 10 }">
            {{ row.stock }} {{ row.stock < 10 ? '· 低库存' : '' }}
          </b>
        </template>
      </el-table-column>
      <el-table-column prop="sales" label="销量" />
      <el-table-column label="上架">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status"
            :active-value="1"
            :inactive-value="0"
            @change="(v) => toggle(row, v)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="118">
        <template #default="{ row }">
          <div class="row">
            <el-button type="primary" link @click="edit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      :total="total"
      :current-page="page"
      layout="total,prev,pager,next"
      @current-change="load"
    />
    <el-dialog v-model="show" :title="form.id ? '编辑商品' : '新增商品'" width="740px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="本草封面"><ImageUpload v-model="form.cover" /></el-form-item>
        <div class="two">
          <el-form-item label="商品名称" required>
            <el-input v-model.trim="form.name" maxlength="100" />
          </el-form-item>
          <el-form-item label="所属分类" required>
            <el-select filterable v-model="form.categoryId">
              <el-option v-for="c in cats" :key="c.id" :value="c.id" :label="c.name" />
            </el-select>
          </el-form-item>
          <el-form-item label="价格（元）" required>
            <el-input-number v-model="form.price" :min="0" :precision="2" />
          </el-form-item>
          <el-form-item v-if="form.id" label="库存">
            {{ form.stock }}（补货请使用「采购入库」）
          </el-form-item>
          <el-form-item v-else label="初始库存" required>
            <el-input-number v-model="form.stock" :min="0" :precision="0" />
          </el-form-item>
          <el-form-item v-for="(label, k) in fields" :key="k" :label="label">
            <el-input
              v-model.trim="form[k]"
              :maxlength="k === 'tags' ? 200 : k === 'nature' ? 100 : 60"
            />
          </el-form-item>
          <el-form-item v-for="(label, k) in texts" :key="k" :label="label">
            <el-input
              type="textarea"
              v-model="form[k]"
              :rows="3"
              :maxlength="k === 'description' ? 15000 : 4000"
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button type="primary" :loading="busy" @click="save">保存商品</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<style scoped>
.two {
  row-gap: 0;
}
</style>
