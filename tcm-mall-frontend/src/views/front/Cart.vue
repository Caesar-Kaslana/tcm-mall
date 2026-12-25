<script setup>
import { ref, computed, watch } from 'vue'
import { useCartStore } from '../../store'
import { confirmAction } from '../../utils/actions'
import { money, imagePath, calcShipping } from '../../utils/mall'
import Checkout from '../../components/Checkout.vue'
const cart = useCartStore(),
  ids = ref([]),
  checkout = ref(),
  busy = ref(false)
const selected = computed(() => cart.items.filter((g) => ids.value.includes(g.id)))
const amount = computed(
  () => selected.value.reduce((c, g) => c + Math.round(g.goodsPrice * 100) * g.quantity, 0) / 100,
)
const shipping = computed(() => calcShipping(amount.value))
const all = computed({
  get: () => !!cart.items.length && cart.items.length === selected.value.length,
  set: (yes) => (ids.value = yes ? cart.items.map((g) => g.id) : []),
})
let initial = true
watch(
  () => cart.items,
  (rows) => {
    if (initial && rows.length) {
      all.value = true
      initial = false
    } else ids.value = selected.value.map((g) => g.id)
  },
  { immediate: true },
)
async function change(id, qty) {
  if (qty === null && !(await confirmAction('从购物车移除这件商品？'))) return
  busy.value = true
  try {
    if (qty === null) await cart.remove(id)
    else if (qty) await cart.update(id, qty)
  } catch (err) {
    await cart.refresh()
    throw err
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <div class="page stack">
    <h1>
      购物车
      <small>共 {{ cart.count }} 件</small>
    </h1>
    <template v-if="cart.items.length">
      <section class="panel">
        <el-checkbox v-model="all" :indeterminate="!all && !!selected.length">全选</el-checkbox>
        <div class="line between wrapline" v-for="g in cart.items" :key="g.id">
          <div class="row info">
            <el-checkbox-group v-model="ids">
              <el-checkbox :value="g.id" :aria-label="g.goodsName"><span /></el-checkbox>
            </el-checkbox-group>
            <img class="thumb" :src="imagePath(g.goodsCover)" alt="" />
            <router-link :to="'/goods/' + g.goodsId">
              {{ g.goodsName }}
              <br />
              <small>{{ money(g.goodsPrice) }}</small>
            </router-link>
          </div>
          <el-input-number
            :model-value="g.quantity"
            :min="1"
            :precision="0"
            :disabled="busy"
            @change="(q) => change(g.id, q)"
          />
          <strong class="danger">{{ money(g.goodsPrice * g.quantity) }}</strong>
          <button class="muted" :disabled="busy" @click="change(g.id, null)">移除</button>
        </div>
      </section>
      <section class="panel between wrapline">
        <div class="progress">
          <p>
            {{
              shipping.gap
                ? '再凑 ' + money(shipping.gap) + ' 即可享包邮，当前预估运费 ¥12'
                : '已享满 199 包邮'
            }}
          </p>
          <el-progress :percentage="Math.min(100, (amount * 100) / 199)" :show-text="false" />
        </div>
        <div class="row wrapline">
          <span>已选 {{ selected.length }} 种　小计</span>
          <strong class="price">{{ money(amount) }}</strong>
          <el-button
            type="primary"
            size="large"
            :disabled="!selected.length || busy"
            @click="checkout.open({ cartIds: [...ids] }, amount)"
          >
            去结算
          </el-button>
        </div>
      </section>
    </template>
    <el-empty v-else description="购物车还是空的">
      <router-link class="cta" to="/goods">去本草馆逛逛</router-link>
    </el-empty>
    <Checkout ref="checkout" />
  </div>
</template>
<style scoped>
.info {
  width: 40%;
}
.progress {
  width: min(100%, 410px);
  font-size: 14px;
  color: var(--tcm-primary);
}
.el-progress {
  margin: 10px 0;
}
.el-input-number {
  width: 130px;
}
@media (max-width: 720px) {
  .info {
    width: 100%;
  }
  .line {
    row-gap: 16px;
  }
}
</style>
