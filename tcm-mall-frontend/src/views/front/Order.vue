<script setup>
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { confirmAction } from '../../utils/actions'
import * as api from '../../api/order'
import { addReview } from '../../api/review'
import Checkout from '../../components/Checkout.vue'
import OrderInfo from '../../components/OrderInfo.vue'
const tabs = ['全部', '待付款', '待发货', '待收货', '已完成', '售后退款']
const active = ref(0),
  orders = ref([]),
  detail = ref(null),
  checkout = ref(),
  busy = ref(false)
const dialog = ref(false),
  target = ref({}),
  content = ref(''),
  rating = ref(5)
let version = 0
async function load() {
  const id = ++version,
    tab = active.value
  const rows = await api.list(tab > 0 && tab < 5 ? tab - 1 : undefined)
  if (id === version)
    orders.value = tab === 5 ? rows.filter((o) => o.refundStatus || o.status >= 5) : rows
}
onMounted(load)
watch(active, load)
async function act(row, receive) {
  if (!(await confirmAction(receive ? '确认已收到全部商品？' : '确定取消该订单？'))) return
  await (receive ? api.receive(row.id) : api.cancel(row.id))
  await load()
}
function open(orderId, goodsId) {
  target.value = { orderId, goodsId }
  content.value = ''
  rating.value = 5
  dialog.value = true
}
async function submit() {
  busy.value = true
  try {
    const { orderId, goodsId } = target.value
    if (goodsId) {
      await addReview({ orderId, goodsId, rating: rating.value, content: content.value })
      ElMessage.success('评价已提交，商品评分已更新')
    } else await api.refund(orderId, content.value)
    dialog.value = false
    await load()
  } finally {
    busy.value = false
  }
}
async function view(id) {
  detail.value = await api.detail(id)
}
</script>
<template>
  <div class="page stack">
    <h1>我的订单</h1>
    <div class="row wrapline">
      <button
        v-for="(name, i) in tabs"
        :key="i"
        class="chip"
        :class="{ active: active === i }"
        @click="active = i"
      >
        {{ name }}
      </button>
    </div>
    <section class="panel stack" v-for="o in orders" :key="o.id">
      <OrderInfo :order="o">
        <template #line="{ item }">
          <el-button
            v-if="o.status === 3"
            link
            type="primary"
            :disabled="item.reviewed"
            @click="open(o.id, item.goodsId)"
          >
            {{ item.reviewed ? '已评价' : '评价商品' }}
          </el-button>
        </template>
      </OrderInfo>
      <div class="row wrapline actions">
        <el-button @click="view(o.id)">查看详情</el-button>
        <template v-if="o.status === 0">
          <el-button @click="act(o, false)">取消订单</el-button>
          <el-button type="primary" @click="checkout.cashier(o)">立即支付</el-button>
        </template>
        <el-button v-if="[1, 2, 3].includes(o.status)" @click="open(o.id)">申请退款</el-button>
        <el-button v-if="o.status === 2" type="primary" @click="act(o, true)">确认收货</el-button>
      </div>
    </section>
    <el-empty v-if="!orders.length" description="暂无相关订单" />
    <Checkout ref="checkout" in-orders @paid="load" />
    <el-drawer :model-value="!!detail" title="订单详情" size="520px" @close="detail = null">
      <OrderInfo v-if="detail" :order="detail" detail />
    </el-drawer>
    <el-dialog v-model="dialog" width="470px" :title="target.goodsId ? '评价商品' : '申请退款'">
      <div class="stack">
        <el-rate v-if="target.goodsId" v-model="rating" show-text />
        <el-input
          type="textarea"
          :rows="4"
          :maxlength="target.goodsId ? 2000 : 255"
          v-model.trim="content"
          :placeholder="target.goodsId ? '写下真实使用感受' : '请填写退款原因'"
        />
        <el-button type="primary" :loading="busy" :disabled="!content || !rating" @click="submit">
          提交
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>
<style scoped>
.actions {
  justify-content: flex-end;
}
</style>
