<script setup>
import { ref, onMounted } from 'vue'
import { Right, ArrowRight, Bell, MagicStick } from '@element-plus/icons-vue'
import { list as banners } from '../../api/banner'
import { list as notices } from '../../api/notice'
import { categories, goodsList } from '../../api/goods'
import { imagePath, dateTime } from '../../utils/mall'
import { useAiStore } from '../../store'
import GoodsCard from '../../components/GoodsCard.vue'
const ai = useAiStore()
const defaults = ['道地本草精选', '四季茶饮', '蕲艾温养'].map((title, i) => ({
  title,
  image: '/images/banners/banner-' + ['herbs', 'tea', 'moxa'][i] + '.png',
  linkUrl: '/goods?categoryId=' + [1, 10, 8][i],
}))
const slides = ref(defaults),
  news = ref([]),
  notice = ref(null)
const sections = ref([
  { title: '镇店甄选', sort: 'default', items: [] },
  { title: '热销好物', sort: 'sales_desc', items: [] },
])
const illustrations = { 中药材: 'astragalus', 养生器材: 'moxa-sticks', 药食同源: 'chrysanthemum-tea' }
const cats = ref(Object.keys(illustrations).map((name, i) => ({ name, id: i + 1 })))
const effects = { 补气养血: '补气', 清肝明目: '明目', 温经散寒: '温经', 祛湿健脾: '祛湿' }
const questions = [
  '经常熬夜眼睛干涩，怎么选茶饮？',
  '送长辈的本草礼盒推荐',
  '黄芪和人参有什么区别？',
  '肩颈酸痛怎么挑按摩器？',
]
const subtitle = (image) =>
  image?.includes('moxa')
    ? '一缕蕲艾香，细品温养时光'
    : image?.includes('tea')
      ? '一盏清香，品味四季草木'
      : '循四时节气，寻山川好药材'
const link = (url) => (/^\/(goods|ai)([/?#]|$)/.test(url) ? url : '/goods')
onMounted(async () => {
  await Promise.allSettled([
    banners().then((data) => (slides.value = data)),
    categories(0).then((data) => (cats.value = data)),
    notices().then((data) => (news.value = data)),
    ...sections.value.map(
      async (section) =>
        (section.items = (await goodsList({ pageNum: 1, pageSize: 4, sort: section.sort })).list),
    ),
  ])
})
</script>
<template>
  <div class="page home">
    <el-carousel
      v-if="slides.length"
      class="hero"
      height="var(--hero-height)"
      :interval="6500"
      arrow="hover"
    >
      <el-carousel-item v-for="s in slides" :key="s.image">
        <img :src="imagePath(s.image)" alt="" />
        <div class="copy">
          <div class="eyebrow">本草济世　·　四时养生</div>
          <h1>{{ s.title || '道地本草精选' }}</h1>
          <p>{{ subtitle(s.image) }}</p>
          <router-link class="cta" :to="link(s.linkUrl)">
            探索本草馆
            <el-icon><Right /></el-icon>
          </router-link>
        </div>
      </el-carousel-item>
    </el-carousel>
    <div class="categories">
      <router-link
        v-for="cat in cats"
        :key="cat.id"
        class="panel lift category between"
        :to="{ path: '/goods', query: { categoryId: cat.id } }"
      >
        <div>
          <h3>{{ cat.name }}</h3>
          <small>
            进入选购
            <el-icon><ArrowRight /></el-icon>
          </small>
        </div>
        <img :src="'/images/goods/' + (illustrations[cat.name] || 'goji') + '.png'" alt="" />
      </router-link>
    </div>
    <div class="effects row wrapline">
      <b class="serif">按功效寻本草</b>
      <router-link
        class="chip"
        v-for="(keyword, label) in effects"
        :key="label"
        :to="{ path: '/goods', query: { keyword } }"
      >
        {{ label }}
      </router-link>
    </div>
    <section class="guide between">
      <div>
        <div class="eyebrow">本草问诊</div>
        <h2>AI 本草智能导购</h2>
        <router-link to="/ai">
          进入问诊室
          <el-icon><Right /></el-icon>
        </router-link>
      </div>
      <div class="two">
        <button v-for="q in questions" :key="q" class="row" @click="ai.ask(q)">
          <el-icon><MagicStick /></el-icon>
          {{ q }}
        </button>
      </div>
    </section>
    <section v-for="section in sections" :key="section.sort">
      <div class="between heading">
        <h2 class="title">{{ section.title }}</h2>
        <router-link class="link" :to="'/goods?sort=' + section.sort">
          查看全部
          <el-icon><ArrowRight /></el-icon>
        </router-link>
      </div>
      <div class="grid"><GoodsCard v-for="g in section.items" :key="g.id" :item="g" /></div>
      <el-empty v-if="!section.items.length" description="暂无在售商品" />
    </section>
    <section v-if="news.length">
      <div class="heading"><h2 class="title">本草公告</h2></div>
      <div class="panel">
        <button v-for="n in news" :key="n.id" class="between line news" @click="notice = n">
          <span>
            <el-icon class="gold"><Bell /></el-icon>
            　{{ n.title }}
          </span>
          <small>{{ dateTime(n.createTime)?.slice(0, 10) }}</small>
        </button>
      </div>
    </section>
    <el-dialog :model-value="!!notice" :title="notice?.title" width="550px" @close="notice = null">
      <p class="prose">{{ notice?.content }}</p>
    </el-dialog>
  </div>
</template>
<style scoped>
.home {
  padding-top: 22px;
}
.hero {
  --hero-height: min(34.5vw, 450px);
  border-radius: 22px;
  overflow: hidden;
}
.hero img {
  width: 100%;
  height: 100%;
}
.copy {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  flex-direction: column;
  padding-left: 7%;
  color: #213e30;
}
.copy h1 {
  font-size: clamp(29px, 4.3vw, 61px);
  margin: 12px 0 8px;
  letter-spacing: 0.07em;
  max-width: 42%;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.copy p {
  font: 500 clamp(14px, 1.4vw, 20px) var(--serif);
  letter-spacing: 0.09em;
}
.copy .cta {
  margin-top: clamp(16px, 2.6vw, 36px);
}
.hero :deep(.el-carousel__button) {
  background: #365942;
  border-radius: 5px;
  height: 4px;
}
.categories {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
  margin: 22px 0;
}
.category {
  padding: 0 0 0 8%;
  overflow: hidden;
  background: #edece0;
  color: #274936;
}
.category:nth-child(2) {
  background: #f3e7da;
  color: #813c2f;
}
.category:nth-child(3) {
  background: #f0eada;
  color: #775730;
}
.category img {
  width: 48%;
  height: 118px;
  mask-image: linear-gradient(90deg, transparent, #000 55%);
}
.category h3 {
  font-size: 22px;
  margin-bottom: 7px;
}
.effects {
  justify-content: center;
  gap: 18px;
}
.effects b {
  font-size: 17px;
}
.effects .chip {
  background: var(--tcm-surface);
  padding: 6px 22px;
}
.effects .chip:hover {
  background: var(--tcm-primary);
}
.guide {
  background: radial-gradient(ellipse at bottom left, #426e54, transparent 65%), #213e32;
  color: #fff9ea;
  margin-top: 28px;
  border-radius: 18px;
  padding: 30px 4%;
}
.guide .eyebrow,
.guide .el-icon {
  color: #e7c288;
}
.guide h2 {
  margin: 4px 0 12px;
}
.guide a {
  color: #fff9ea;
  font-size: 14px;
}
.guide button {
  border: 1px solid #ffffff38;
  border-radius: 10px;
  padding: 12px 16px;
  text-align: left;
  color: inherit;
  background: #ffffff0a;
  font-size: 14px;
}
.guide button:hover {
  background: #ffffff20;
}
.guide .two {
  gap: 12px;
  width: 65%;
}
.heading {
  margin: 38px 0 18px;
}
.news {
  width: 100%;
  text-align: left;
}
.news:last-child {
  border: 0;
}
.news small {
  flex: none;
}
@media (max-width: 850px) {
  .guide {
    flex-direction: column;
    align-items: stretch;
  }
  .guide .two {
    width: 100%;
  }
  .category h3 {
    font-size: 17px;
  }
  .category img {
    height: 92px;
    width: 40%;
  }
  .effects {
    gap: 8px;
  }
  .effects .chip {
    padding: 5px 10px;
  }
}
@media (max-width: 660px) {
  .hero {
    --hero-height: 260px;
  }
  .hero img {
    object-position: 64% center;
  }
  .copy {
    background: linear-gradient(90deg, #f6efe3fa, #f6efe3d9 36%, transparent 75%);
    padding-left: 5%;
  }
  .copy h1 {
    font-size: 26px;
    max-width: 76%;
  }
  .copy p {
    font-size: 12px;
    letter-spacing: 0;
  }
  .copy .cta {
    padding: 8px 14px;
  }
  .hero :deep(.el-carousel__arrow) {
    display: none;
  }
  .categories {
    gap: 7px;
    margin: 14px 0;
  }
  .category {
    padding: 0;
    flex-direction: column-reverse;
    gap: 4px;
    text-align: center;
  }
  .category small {
    display: none;
  }
  .category img {
    mask-image: none;
    height: 68px;
    width: 100%;
  }
  .category h3 {
    font-size: 15px;
  }
  .effects b {
    display: none;
  }
  .effects .chip {
    padding: 4px 8px;
    font-size: 12px;
  }
  .guide {
    padding: 20px;
  }
  .guide h2 {
    display: inline-block;
    margin-right: 14px;
  }
  .guide button {
    padding: 8px 12px;
  }
  .guide .two {
    gap: 7px;
  }
}
</style>
