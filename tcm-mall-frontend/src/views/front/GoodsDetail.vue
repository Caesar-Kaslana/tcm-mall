<script setup>
import { ref, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { goodsDetail, goodsReviews } from '../../api/goods'
import * as favorites from '../../api/favorite'
import { money, imagePath } from '../../utils/mall'
import { useActions } from '../../utils/actions'
import Checkout from '../../components/Checkout.vue'
import ReviewList from '../../components/ReviewList.vue'
const { auth, add, authenticated, ai } = useActions()
const id = Number(useRoute().params.id)
const item = ref(),
  fav = ref(false),
  qty = ref(1),
  checkout = ref(),
  tab = ref('intro'),
  failed = ref(false)
const reviews = ref([]),
  page = ref(1),
  loaded = ref(false)
const fields = {
  description: '商品描述',
  effect: '中医功效',
  usage: '用法用量',
  contraindication: '用药禁忌与注意事项',
}
const stars = computed(() =>
  [5, 4, 3, 2, 1].map((n) => ({ n, count: reviews.value.filter((r) => r.rating === n).length })),
)
let alive = true
onUnmounted(() => (alive = false))
async function load() {
  try {
    item.value = await goodsDetail(id)
  } catch {
    failed.value = true
  }
}
async function loadReviews() {
  // The public endpoint exposes no histogram. Read each page once, on demand.
  reviews.value = []
  for (let i = 1; alive; i++) {
    const data = await goodsReviews(id, { pageNum: i, pageSize: 100 })
    reviews.value.push(...data.list)
    item.value.rating = data.averageRating
    item.value.reviewCount = data.reviewCount
    if (data.list.length < 100 || reviews.value.length >= data.reviewCount) break
  }
  loaded.value = true
}
const loadingReviews = ref(false)
watch(tab, async (value) => {
  if (value !== 'reviews' || loaded.value || loadingReviews.value) return
  loadingReviews.value = true
  try {
    await loadReviews()
  } finally {
    loadingReviews.value = false
  }
})
onMounted(load)
onMounted(async () => {
  if (auth.isLoggedIn) fav.value = await favorites.check(id)
})
async function toggle() {
  if (authenticated()) fav.value = await favorites.toggle(id)
}
function buy() {
  if (authenticated())
    checkout.value.open({ goodsId: id, quantity: qty.value }, item.value.price * qty.value)
}
</script>
<template>
  <div v-if="item" class="page stack">
    <div class="muted">
      <router-link to="/goods">本草馆</router-link>
      　/　{{ item.categoryName }}　/　{{ item.name }}
    </div>
    <section class="panel two product">
      <img :src="imagePath(item.cover)" :alt="item.name" />
      <div class="stack">
        <div class="row wrapline">
          <span
            class="tag"
            v-for="label in [item.origin, item.spec, item.nature].filter(Boolean)"
            :key="label"
          >
            {{ label }}
          </span>
        </div>
        <h1>{{ item.name }}</h1>
        <div class="row wrapline">
          <el-rate disabled allow-half :model-value="item.reviewCount ? Number(item.rating) : 0" />
          <span>{{ item.reviewCount ? item.rating + ' 分' : '暂无评分' }}</span>
          <button class="link" @click="tab = 'reviews'">{{ item.reviewCount }} 条评价</button>
        </div>
        <div class="pricebox between wrapline">
          <span class="price">{{ money(item.price) }}</span>
          <small>满 ¥199 包邮</small>
        </div>
        <div class="row">
          <span>数量</span>
          <el-input-number
            v-model="qty"
            :min="1"
            :max="item.stock || 1"
            :precision="0"
            :disabled="!item.stock"
          />
          <small>库存 {{ item.stock }} · 已售 {{ item.sales }}</small>
        </div>
        <div class="row wrapline">
          <el-button size="large" type="primary" :disabled="!item.stock || !qty" @click="add(id, qty)">
            加入购物车
          </el-button>
          <el-button size="large" type="danger" :disabled="!item.stock || !qty" @click="buy">
            立即购买
          </el-button>
          <el-button size="large" @click="toggle">{{ fav ? '★ 取消收藏' : '☆ 收藏' }}</el-button>
        </div>
        <button
          class="chip consult"
          @click="
            ai.ask(
              '想了解' +
                item.name +
                '，它适合什么体质，有哪些禁忌？商品功效：' +
                (item.effect || '暂无说明'),
            )
          "
        >
          ✧　问问 AI 适配体质　→
        </button>
      </div>
    </section>
    <el-tabs class="panel" v-model="tab">
      <el-tab-pane name="intro" label="本草典籍详情">
        <div class="two">
          <article
            v-for="(title, key) in fields"
            :key="key"
            class="panel"
            :class="{ caution: key === 'contraindication' }"
          >
            <h3>{{ title }}</h3>
            <p class="prose">{{ item[key] || '暂无说明，请咨询专业人士' }}</p>
          </article>
        </div>
      </el-tab-pane>
      <el-tab-pane name="reviews" :label="'用户评价 (' + item.reviewCount + ')'">
        <div v-loading="loadingReviews">
          <div class="row distribution" v-if="loaded && reviews.length">
            <h2 class="gold">{{ Number(item.rating).toFixed(1) }} 分</h2>
            <div class="flex">
              <div class="row" v-for="s in stars" :key="s.n">
                {{ s.n }} 星
                <el-progress
                  class="flex"
                  :show-text="false"
                  color="#C59B5F"
                  :percentage="(s.count * 100) / reviews.length"
                />
                {{ s.count }}
              </div>
            </div>
          </div>
          <ReviewList :items="reviews.slice((page - 1) * 10, page * 10)" />
          <el-pagination
            v-if="reviews.length > 10"
            v-model:current-page="page"
            :total="reviews.length"
            layout="prev,pager,next"
          />
        </div>
      </el-tab-pane>
    </el-tabs>
    <Checkout ref="checkout" @created="load" />
  </div>
  <el-empty v-else-if="failed" description="商品已下架或暂时无法加载">
    <router-link to="/goods">返回本草馆</router-link>
  </el-empty>
</template>
<style scoped>
.product {
  align-items: center;
  gap: 4%;
  padding: 3%;
}
.product img {
  width: 100%;
  aspect-ratio: 1.12;
  border-radius: 14px;
}
.pricebox {
  background: #faf0e7;
  border-radius: 14px;
  padding: 12px 20px;
}
.pricebox span {
  font-size: 32px;
}
.consult {
  align-self: start;
  background: var(--tcm-light);
  border: none;
}
.consult:hover {
  background: var(--tcm-primary);
}
article h3 {
  color: var(--tcm-primary);
  margin-bottom: 12px;
}
.caution {
  border-color: var(--tcm-accent);
  background: #fff7f0;
}
.caution h3 {
  color: var(--tcm-accent);
}
.distribution {
  max-width: 500px;
  gap: 40px;
}
.distribution .row {
  font-size: 13px;
}
@media (max-width: 720px) {
  .product {
    gap: 18px;
  }
  .el-input-number {
    width: 116px;
  }
  .product .el-button {
    padding: 8px 12px;
  }
}
</style>
