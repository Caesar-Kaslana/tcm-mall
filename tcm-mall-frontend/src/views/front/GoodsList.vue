<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { categories, goodsList } from '../../api/goods'
import GoodsCard from '../../components/GoodsCard.vue'
const route = useRoute(),
  router = useRouter()
const cats = ref([]),
  filters = ref({}),
  result = ref({ list: [], total: 0 }),
  loading = ref(false)
const sorts = {
  default: '综合推荐',
  sales_desc: '销量优先',
  price_asc: '价格升序',
  price_desc: '价格降序',
}
const roots = computed(() => cats.value.filter((c) => !c.parentId))
const root = computed(() => {
  const cat = cats.value.find((c) => c.id === filters.value.categoryId)
  return cat?.parentId || cat?.id
})
const children = computed(() => cats.value.filter((c) => root.value && c.parentId === root.value))
onMounted(async () => (cats.value = await categories()))
function resetFilters() {
  filters.value = { sort: 'default', pageNum: 1 }
  return router.push('/goods')
}
function apply(changes = {}) {
  const q = { ...filters.value, pageNum: 1, ...changes }
  if (q.minPrice != null && q.maxPrice != null && q.minPrice > q.maxPrice)
    return ElMessage.warning('最低价不能高于最高价')
  router.push({
    path: '/goods',
    query: Object.fromEntries(Object.entries(q).filter(([, v]) => v != null && v !== '')),
  })
}
let version = 0
watch(
  () => route.query,
  async (q) => {
    if (route.path !== '/goods') return
    filters.value = {
      categoryId: Number(q.categoryId) || undefined,
      keyword: q.keyword || '',
      minPrice: q.minPrice ? Number(q.minPrice) : undefined,
      maxPrice: q.maxPrice ? Number(q.maxPrice) : undefined,
      sort: Object.hasOwn(sorts, q.sort) ? q.sort : 'default',
      pageNum: Math.max(1, Number(q.pageNum) || 1),
    }
    const id = ++version
    loading.value = true
    try {
      const page = await goodsList({ ...filters.value, pageSize: 12 })
      if (id === version) result.value = page
    } finally {
      if (id === version) loading.value = false
    }
  },
  { immediate: true },
)
</script>
<template>
  <div class="page stack">
    <div class="between">
      <h1>本草馆</h1>
      <small>共 {{ result.total }} 件商品</small>
    </div>
    <section class="panel stack">
      <div class="row wrapline">
        <b>品类</b>
        <button class="chip" :class="{ active: !root }" @click="apply({ categoryId: undefined })">
          全部
        </button>
        <button
          v-for="c in roots"
          :key="c.id"
          class="chip"
          :class="{ active: root === c.id }"
          @click="apply({ categoryId: c.id })"
        >
          {{ c.name }}
        </button>
      </div>
      <div v-if="children.length" class="row wrapline">
        <b>细分</b>
        <button
          v-for="c in [{ id: root, name: '不限' }, ...children]"
          :key="c.id"
          class="chip"
          :class="{ active: filters.categoryId === c.id }"
          @click="apply({ categoryId: c.id })"
        >
          {{ c.name }}
        </button>
      </div>
      <form class="toolbar" @submit.prevent="apply()">
        <el-input
          v-model.trim="filters.keyword"
          clearable
          placeholder="搜索商品名称或功效"
          maxlength="100"
        />
        <div class="row">
          <el-input-number
            v-model="filters.minPrice"
            :controls="false"
            :min="0"
            :precision="2"
            placeholder="最低价"
          />
          —
          <el-input-number
            v-model="filters.maxPrice"
            :controls="false"
            :min="0"
            :precision="2"
            placeholder="最高价"
          />
        </div>
        <el-button type="primary" native-type="submit">筛选</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </form>
    </section>
    <div class="row wrapline">
      <button
        class="chip"
        v-for="(s, id) in sorts"
        :key="id"
        :class="{ active: filters.sort === id }"
        @click="apply({ sort: id })"
      >
        {{ s }}
      </button>
    </div>
    <div v-loading="loading">
      <div v-if="result.list.length" class="grid">
        <GoodsCard v-for="item in result.list" :key="item.id" :item="item" />
      </div>
      <el-empty v-else description="没有匹配的本草，试试其他分类或价格">
        <router-link class="cta" to="/goods">浏览全部</router-link>
      </el-empty>
    </div>
    <el-pagination
      v-if="result.total > 12"
      :current-page="filters.pageNum"
      :page-size="12"
      :total="result.total"
      :pager-count="5"
      layout="prev,pager,next"
      @current-change="(pageNum) => apply({ pageNum })"
    />
  </div>
</template>
<style scoped>
.el-input-number {
  width: 115px;
}
b {
  margin-right: 12px;
}
.toolbar {
  border-top: 1px solid var(--tcm-border);
  padding-top: 16px;
}
</style>
