<script setup>
import { money, imagePath, ORDER_STATUS_MAP, dateTime, PAY_METHODS } from '../utils/mall'
defineProps({ order: Object, detail: Boolean })
</script>
<template>
  <div class="stack">
    <div class="between wrapline">
      <div>
        <strong>{{ order.orderNo }}</strong>
        　
        <small>{{ dateTime(order.createTime) }}</small>
      </div>
      <span class="tag">{{ ORDER_STATUS_MAP[order.status] }}</span>
    </div>
    <div v-if="detail" class="prose">
      {{ order.receiverName }}　{{ order.receiverPhone }}
      <br />
      {{ order.receiverAddress }}
      <br />
      {{ PAY_METHODS[order.payMethod] }}
      {{ dateTime(order.payTime) }}
    </div>
    <div v-for="g in order.details" :key="g.id" class="row wrapline line">
      <img :src="imagePath(g.goodsCover)" alt="" class="thumb" />
      <div class="flex">
        {{ g.goodsName }}
        <br />
        <small>{{ money(g.goodsPrice) }} × {{ g.quantity }}</small>
      </div>
      <strong>{{ money(g.subtotal) }}</strong>
      <slot name="line" :item="g" />
    </div>
    <div class="muted">
      <p v-if="order.remark" class="prose">备注　{{ order.remark }}</p>
      <p v-if="order.trackingNo">物流单号　{{ order.trackingNo }}　{{ dateTime(order.shipTime) }}</p>
      <p v-if="order.refundStatus" class="danger prose">
        {{ ['', '退款待审核', '退款已通过', '退款已拒绝'][order.refundStatus] }}　{{
          order.refundReason
        }}
        <br v-if="order.refundRemark" />
        {{ order.refundRemark ? '审核说明　' + order.refundRemark : '' }}
      </p>
    </div>
    <div class="between wrapline">
      <small>商品 {{ money(order.goodsAmount) }}　运费 {{ money(order.shippingFee) }}</small>
      <span>
        {{ order.status === 6 ? '已退款' : order.payTime ? '实付' : '应付' }}　
        <strong class="price">{{ money(order.totalAmount) }}</strong>
      </span>
    </div>
  </div>
</template>
