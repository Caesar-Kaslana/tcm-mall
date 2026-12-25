<script setup>
import { ref } from 'vue'
import * as api from '../api/order'
import { list } from '../api/address'
import { useCartStore } from '../store'
import { calcShipping, money, addressText, PAY_METHODS } from '../utils/mall'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import AddressEditor from './AddressEditor.vue'
const emit = defineEmits(['created', 'paid'])
const props = defineProps({ inOrders: Boolean })
const cart = useCartStore(),
  router = useRouter()
const editor = ref(),
  addresses = ref([]),
  addressId = ref(),
  remark = ref(''),
  method = ref('WECHAT')
const show = ref(false),
  order = ref(null),
  busy = ref(false),
  payload = ref({}),
  amount = ref(0)
async function refresh(saved) {
  addresses.value = await list()
  addressId.value = saved?.id ?? (addresses.value.find((a) => a.isDefault) || addresses.value[0])?.id
}
async function open(data, total) {
  if (busy.value) return
  payload.value = data
  amount.value = total
  remark.value = ''
  order.value = null
  method.value = 'WECHAT'
  await refresh()
  show.value = true
}
function cashier(row) {
  order.value = row
  method.value = 'WECHAT'
  show.value = true
}
async function submit() {
  if (busy.value) return
  busy.value = true
  try {
    if (order.value) {
      const paid = await api.pay(order.value.orderNo, method.value)
      show.value = false
      ElMessage.success('模拟支付成功')
      emit('paid', paid)
      if (!props.inOrders) await router.push('/order')
    } else {
      const data = { ...payload.value, addressId: addressId.value, remark: remark.value }
      order.value = await (data.goodsId ? api.buyNow(data) : api.create(data))
      emit('created', order.value)
      await cart.refresh()
    }
  } finally {
    busy.value = false
  }
}
defineExpose({ open, cashier })
</script>
<template>
  <el-dialog
    v-model="show"
    width="540px"
    :title="order ? '模拟收银台' : '确认订单'"
    :close-on-click-modal="false"
    :close-on-press-escape="!busy"
    :show-close="!busy"
  >
    <div class="stack">
      <template v-if="!order">
        <div class="between">
          <b>收货地址</b>
          <button class="link" @click="editor.open()">＋ 新增地址</button>
        </div>
        <p v-if="!addresses.length">还没有收货地址，请先新增。</p>
        <label v-for="a in addresses" :key="a.id" class="row address">
          <input type="radio" v-model="addressId" :value="a.id" />
          <span>
            {{ a.receiverName }}　{{ a.receiverPhone }} {{ a.isDefault ? '· 默认' : '' }}
            <br />
            {{ addressText(a) }}
          </span>
        </label>
        <el-input v-model="remark" type="textarea" maxlength="255" placeholder="订单备注（选填）" />
        <div class="between">
          商品 {{ money(amount) }}　运费 {{ money(calcShipping(amount).fee) }}
          <strong class="price">{{ money(calcShipping(amount).total) }}</strong>
        </div>
      </template>
      <template v-else>
        <p>订单号　{{ order.orderNo }}</p>
        <div class="between">
          应付金额
          <strong class="price">{{ money(order.totalAmount) }}</strong>
        </div>
        <small>仅用于模拟支付演示，不会实际扣款。关闭后可在我的订单继续支付。</small>
      </template>
      <div>
        <b>支付方式</b>
        <el-radio-group v-model="method" class="row">
          <el-radio v-for="(label, id) in PAY_METHODS" :key="id" :value="id">{{ label }}</el-radio>
        </el-radio-group>
      </div>
      <el-button
        type="primary"
        size="large"
        :disabled="!order && !addressId"
        :loading="busy"
        @click="submit"
      >
        {{ order ? '确认模拟支付' : '提交订单' }}
      </el-button>
    </div>
  </el-dialog>
  <AddressEditor ref="editor" @saved="refresh" />
</template>
<style scoped>
.address {
  cursor: pointer;
  background: var(--tcm-bg);
  padding: 12px;
  border-radius: 10px;
  overflow-wrap: anywhere;
}
.address input {
  accent-color: var(--tcm-primary);
}
.el-radio-group {
  display: flex;
  margin: 10px 0;
}
.el-radio {
  margin-right: 8px;
}
</style>
