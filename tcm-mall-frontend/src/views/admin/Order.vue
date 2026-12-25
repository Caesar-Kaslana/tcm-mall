<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { usePage } from '../../utils/admin'
import { money, dateTime, ORDER_STATUS_MAP } from '../../utils/mall'
import * as api from '../../api/order'
import OrderInfo from '../../components/OrderInfo.vue'
const filters = ref({}),
  detail = ref(),
  target = ref(),
  show = ref(false),
  text = ref(''),
  approve = ref(true),
  busy = ref(false)
const { rows, loading, page, total, load } = usePage(api.adminList, filters)
async function view(id) {
  detail.value = await api.adminDetail(id)
}
function edit(row) {
  target.value = row
  approve.value = true
  text.value = ''
  show.value = true
}
async function save() {
  busy.value = true
  try {
    if (target.value.status === 1) await api.ship(target.value.id, text.value)
    else await api.decide(target.value.id, approve.value, text.value)
    ElMessage.success('订单状态已更新')
    show.value = false
    await load()
  } finally {
    busy.value = false
  }
}
async function download() {
  const blob = await api.exportCsv(filters.value)
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = 'orders.csv'
  document.body.append(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(link.href), 1000)
}
</script>
<template>
  <div class="panel stack">
    <form class="toolbar" @submit.prevent="load(1)">
      <el-input v-model.trim="filters.orderNo" maxlength="50" clearable placeholder="搜索订单号" />
      <el-select v-model="filters.status" clearable placeholder="全部状态">
        <el-option v-for="(s, i) in ORDER_STATUS_MAP" :key="i" :value="i" :label="s" />
      </el-select>
      <el-button type="primary" native-type="submit">查询</el-button>
      <el-button @click="download">导出 CSV</el-button>
    </form>
    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="orderNo" label="订单号" min-width="190" show-overflow-tooltip />
      <el-table-column label="收货人" min-width="120">
        <template #default="{ row }">
          {{ row.receiverName }}
          <br />
          <small>{{ row.receiverPhone }}</small>
        </template>
      </el-table-column>
      <el-table-column label="总额" width="96">
        <template #default="{ row }">{{ money(row.totalAmount) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <span :class="row.status === 5 ? 'danger' : 'green'">{{ ORDER_STATUS_MAP[row.status] }}</span>
        </template>
      </el-table-column>
      <el-table-column label="下单时间" width="148">
        <template #default="{ row }">{{ dateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="132">
        <template #default="{ row }">
          <div class="row">
            <el-button link type="primary" @click="view(row.id)">详情</el-button>
            <el-button
              v-if="row.status === 1 || row.status === 5"
              link
              type="primary"
              @click="edit(row)"
            >
              {{ row.status === 1 ? '发货' : '退款审核' }}
            </el-button>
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
    <el-drawer :model-value="!!detail" @close="detail = null" title="订单详情" size="520px">
      <OrderInfo v-if="detail" :order="detail" detail />
    </el-drawer>
    <el-dialog v-model="show" width="480px" :title="target?.status === 1 ? '订单发货' : '退款审核'">
      <div class="stack" v-if="target">
        <p>{{ target.orderNo }}　{{ money(target.totalAmount) }}</p>
        <el-input
          v-if="target.status === 1"
          v-model.trim="text"
          maxlength="64"
          placeholder="请填写物流单号"
        />
        <template v-else>
          <p class="prose">退款原因　{{ target.refundReason }}</p>
          <el-radio-group v-model="approve">
            <el-radio :value="true">同意退款</el-radio>
            <el-radio :value="false">拒绝退款</el-radio>
          </el-radio-group>
          <el-input v-model.trim="text" type="textarea" maxlength="255" placeholder="审核说明" />
        </template>
        <el-button type="primary" :loading="busy" :disabled="target.status === 1 && !text" @click="save">
          确认{{ target.status === 1 ? '发货' : approve ? '同意退款' : '拒绝退款' }}
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>
