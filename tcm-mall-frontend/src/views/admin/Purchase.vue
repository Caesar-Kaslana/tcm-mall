<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { list, add, detail } from '../../api/purchase'
import { adminGoods, goodsList } from '../../api/goods'
import { useUserStore } from '../../store'
import { usePage } from '../../utils/admin'
import { money, dateTime } from '../../utils/mall'
import { confirmAction } from '../../utils/actions'
const filters = ref({}),
  form = ref({}),
  busy = ref(false),
  show = ref(false),
  options = ref([]),
  record = ref()
const { rows, total, page, load, loading } = usePage(list, filters)
const route = useRoute(),
  auth = useUserStore()
async function search(keyword = '') {
  const fetch = auth.hasPermission('goods:manage') ? adminGoods.list : goodsList
  options.value = (await fetch({ keyword, pageSize: 100 })).list
}
async function open(id) {
  form.value = { goodsId: id, quantity: 1, unitPrice: 0 }
  await search(id ? String(route.query.name || '') : '')
  show.value = true
}
onMounted(() => {
  if (route.query.goodsId) return open(Number(route.query.goodsId))
})
async function save() {
  const data = form.value
  if (!data.goodsId || !data.quantity || data.unitPrice == null)
    return ElMessage.warning('请填写商品、数量和采购单价')
  if (!(await confirmAction('确认入库 ' + data.quantity + ' 件？库存将同步增加。'))) return
  busy.value = true
  try {
    await add(data)
    show.value = false
    ElMessage.success('已完成采购入库')
    await load(1)
  } finally {
    busy.value = false
  }
}
async function view(id) {
  record.value = await detail(id)
}
</script>
<template>
  <div class="panel stack">
    <form class="toolbar" @submit.prevent="load(1)">
      <el-input v-model.trim="filters.goodsName" maxlength="100" clearable placeholder="搜索采购商品" />
      <el-button native-type="submit">查询</el-button>
      <el-button type="primary" @click="open()">＋ 采购入库</el-button>
    </form>
    <el-table :data="rows" v-loading="loading">
      <el-table-column label="采购单号" min-width="185">
        <template #default="{ row }">
          <button class="link" @click="view(row.id)">{{ row.purchaseNo }}</button>
        </template>
      </el-table-column>
      <el-table-column prop="goodsName" label="商品" min-width="160" />
      <el-table-column prop="quantity" label="数量" />
      <el-table-column label="单价" min-width="110">
        <template #default="{ row }">{{ money(row.unitPrice) }}</template>
      </el-table-column>
      <el-table-column label="采购金额" min-width="120">
        <template #default="{ row }">{{ money(row.totalPrice) }}</template>
      </el-table-column>
      <el-table-column label="供应商" prop="supplier" min-width="150" />
      <el-table-column label="入库时间" min-width="160">
        <template #default="{ row }">{{ dateTime(row.createTime) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination
      :total="total"
      :current-page="page"
      layout="total,prev,pager,next"
      @current-change="load"
    />
    <el-dialog :model-value="!!record" width="460px" title="采购详情" @close="record = null">
      <div v-if="record" class="stack">
        <h3>{{ record.goodsName }}</h3>
        <p>{{ record.purchaseNo }}　{{ dateTime(record.createTime) }}</p>
        <p>{{ record.quantity }} × {{ money(record.unitPrice) }}　合计 {{ money(record.totalPrice) }}</p>
        <p>供应商　{{ record.supplier }}</p>
        <p class="prose">备注　{{ record.remark }}</p>
      </div>
    </el-dialog>
    <el-dialog v-model="show" width="480px" title="新增采购入库">
      <el-form label-width="90px">
        <el-form-item label="商品">
          <el-select
            v-model="form.goodsId"
            remote
            filterable
            :remote-method="search"
            placeholder="输入商品名检索"
          >
            <el-option
              v-for="g in options"
              :key="g.id"
              :label="g.name + ' · 库存 ' + g.stock"
              :value="g.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="采购数量">
          <el-input-number :min="1" :precision="0" v-model="form.quantity" />
        </el-form-item>
        <el-form-item label="采购单价">
          <el-input-number :min="0" :precision="2" v-model="form.unitPrice" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-input v-model.trim="form.supplier" maxlength="100" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" maxlength="255" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="between">
          <strong class="price">{{ money(form.quantity * form.unitPrice) }}</strong>
          <el-button type="primary" :loading="busy" @click="save">确认入库</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>
