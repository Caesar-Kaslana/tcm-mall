<script setup>
import { dateTime } from '../utils/mall'
defineProps({ items: Array, mine: Boolean })
</script>
<template>
  <article class="line" v-for="r in items" :key="r.id">
    <div class="between wrapline">
      <router-link v-if="mine" class="link" :to="'/goods/' + r.goodsId">{{ r.goodsName }}</router-link>
      <b v-else>{{ r.nickname || '本草用户' }}</b>
      <small>{{ dateTime(r.createTime) }}</small>
    </div>
    <el-rate :model-value="r.rating" disabled />
    <p class="prose">{{ r.content }}</p>
    <p v-if="r.reply" class="prose response">商家回复　{{ r.reply }}</p>
  </article>
  <el-empty v-if="!items.length" description="暂无评价" />
</template>
<style scoped>
.response {
  background: var(--tcm-bg);
  padding: 12px 16px;
  color: var(--tcm-primary);
  border-radius: 12px;
  margin-top: 12px;
}
</style>
