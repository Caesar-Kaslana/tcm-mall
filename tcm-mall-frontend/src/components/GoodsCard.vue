<script setup>
import { ShoppingCart } from '@element-plus/icons-vue'
import { imagePath, money } from '../utils/mall'
import { useActions } from '../utils/actions'
defineProps({ item: { type: Object, required: true } })
const { add } = useActions()
</script>
<template>
  <article class="panel lift card">
    <router-link :to="'/goods/' + item.id">
      <img loading="lazy" :src="imagePath(item.cover)" :alt="item.name" />
      <span v-if="item.origin" class="origin">{{ item.origin }}</span>
      <section>
        <h3>{{ item.name }}</h3>
        <p class="muted">{{ item.nature || item.effect || item.spec }}</p>
        <div class="between">
          <small>
            <b class="gold">★</b>
            {{ item.reviewCount ? Number(item.rating).toFixed(1) : '暂无评价' }}
          </small>
          <small>已售 {{ item.sales }}</small>
        </div>
      </section>
    </router-link>
    <div class="between buy">
      <span class="price">{{ money(item.price) }}</span>
      <button
        class="row"
        :aria-label="'加入购物车 ' + item.name"
        :disabled="!item.stock || item.status === 0"
        @click="add(item.id)"
      >
        <el-icon><ShoppingCart /></el-icon>
        <span>{{ item.status === 0 ? '已下架' : item.stock ? '加入购物车' : '缺货' }}</span>
      </button>
    </div>
    <slot />
  </article>
</template>
<style scoped>
.card {
  padding: 0;
  overflow: hidden;
  position: relative;
  display: flex;
  flex-direction: column;
}
.card a {
  flex: 1;
}
.card img {
  width: 100%;
  aspect-ratio: 1.22;
  background: #eee7d8;
}
.origin {
  position: absolute;
  left: 12px;
  top: 12px;
  background: #fffdf9e8;
  color: var(--tcm-primary);
  border-radius: 6px;
  padding: 3px 10px;
  font-size: 12px;
}
section {
  padding: 16px 16px 8px;
}
h3,
p {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
p {
  margin: 5px 0 10px;
}
.buy {
  padding: 0 16px 16px;
}
.buy button {
  border-radius: 9px;
  background: var(--tcm-light);
  color: var(--tcm-primary);
  padding: 7px 10px;
  gap: 5px;
  font-size: 13px;
}
.buy button:hover {
  background: var(--tcm-primary);
  color: white;
}
@media (max-width: 1000px) {
  .buy button span {
    display: none;
  }
  .buy button {
    font-size: 17px;
  }
  section {
    padding: 10px;
  }
  .buy {
    padding: 0 10px 12px;
  }
  h3 {
    font-size: 16px;
  }
  .card small {
    font-size: 11px;
  }
}
</style>
