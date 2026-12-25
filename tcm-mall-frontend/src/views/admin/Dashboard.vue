<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { init, use } from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { dashboard } from '../../api/order'
import { useUserStore } from '../../store'
import { ORDER_STATUS_MAP, money, imagePath, dateTime } from '../../utils/mall'
use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
const auth = useUserStore(),
  data = ref(null),
  trend = ref(),
  pie = ref(),
  pending = ref(true)
const metrics = {
  totalRevenue: '总营收',
  todayRevenue: '今日营收',
  todayOrderCount: '今日订单',
  pendingShipCount: '待发货订单',
  pendingRefundCount: '待审核退款',
  lowStockCount: '低库存预警',
}
const color = ['#2D5A43', '#C59B5F', '#B84A39', '#759782', '#ac856c', '#5b665f']
const charts = []
let observer
function draw(el, option) {
  const chart = init(el)
  charts.push(chart)
  chart.setOption({ color, textStyle: { fontFamily: 'Microsoft YaHei, sans-serif' }, ...option })
  observer.observe(el)
}
onMounted(async () => {
  try {
    data.value = await dashboard()
  } finally {
    pending.value = false
  }
  await nextTick()
  if (!trend.value) return
  observer = new ResizeObserver(() => charts.forEach((chart) => chart.resize()))
  const series = data.value.salesTrend
  draw(trend.value, {
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    grid: { left: 12, right: 12, bottom: 12, top: 62, containLabel: true },
    xAxis: { type: 'category', data: series.map((s) => s.date.slice(5)), axisTick: { show: false } },
    yAxis: [
      { type: 'value', name: '营收（元）', splitLine: { lineStyle: { color: '#eee8de' } } },
      { type: 'value', name: '订单量', minInterval: 1, splitLine: { show: false } },
    ],
    series: [
      {
        type: 'bar',
        name: '营收',
        data: series.map((s) => s.amount),
        barMaxWidth: 34,
        itemStyle: { borderRadius: [6, 6, 0, 0] },
      },
      {
        type: 'line',
        name: '订单量',
        yAxisIndex: 1,
        symbolSize: 9,
        data: series.map((s) => s.orderCount),
      },
    ],
  })
  if (pie.value)
    draw(pie.value, {
      tooltip: { trigger: 'item', formatter: '{b} · ¥{c} ({d}%)', renderMode: 'richText' },
      legend: { type: 'scroll', bottom: 8 },
      series: [
        {
          type: 'pie',
          center: ['50%', '43%'],
          radius: ['41%', '66%'],
          label: { formatter: '{d}%' },
          itemStyle: { borderRadius: 6, borderColor: '#fffdf9', borderWidth: 3 },
          data: data.value.categorySales,
        },
      ],
    })
})
onUnmounted(() => {
  observer?.disconnect()
  charts.forEach((chart) => chart.dispose())
})
</script>
<template>
  <div v-if="data" class="stack">
    <div class="row wrapline summary">
      <span>
        用户总数　
        <b>{{ data.userCount }}</b>
      </span>
      <span>
        商品总数　
        <b>{{ data.goodsCount }}</b>
      </span>
      <span>
        累计订单　
        <b>{{ data.totalOrderCount }}</b>
      </span>
    </div>
    <div class="metrics">
      <section v-for="(label, key) in metrics" :key="key" class="panel lift">
        <small>{{ label }}</small>
        <strong>{{ key.endsWith('Revenue') ? money(data[key]) : data[key] }}</strong>
      </section>
    </div>
    <div class="two charts">
      <section class="panel">
        <h3>近 7 日营收与订单量</h3>
        <div class="chart" ref="trend" />
      </section>
      <section class="panel">
        <h3>分类销售额占比</h3>
        <div v-if="data.categorySales.length" class="chart" ref="pie" />
        <el-empty v-else description="暂无分类销售" />
      </section>
    </div>
    <section class="panel">
      <h3>热销商品排行</h3>
      <el-table :data="data.topGoods">
        <el-table-column label="排名" width="72">
          <template #default="scope">
            <strong :class="{ gold: scope.$index < 3 }">{{ scope.$index + 1 }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="190">
          <template #default="{ row }">
            <div class="row">
              <img class="thumb" :src="imagePath(row.cover)" alt="" />
              {{ row.name }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="销量" prop="sales" />
        <el-table-column label="销售额" min-width="115">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
      </el-table>
    </section>
    <div class="two">
      <section class="panel">
        <h3>最近订单</h3>
        <div class="line between wrapline" v-for="o in data.recentOrders" :key="o.id">
          <div>
            {{ o.orderNo }}
            <br />
            <small>{{ dateTime(o.createTime) }}</small>
          </div>
          <b>{{ money(o.totalAmount) }}</b>
          <span class="tag">{{ ORDER_STATUS_MAP[o.status] }}</span>
        </div>
        <el-empty v-if="!data.recentOrders.length" description="暂无订单" />
      </section>
      <section class="panel">
        <h3>低库存预警</h3>
        <div class="line row wrapline" v-for="g in data.lowStockGoods" :key="g.id">
          <img class="thumb" :src="imagePath(g.cover)" alt="" />
          <div class="flex">
            {{ g.name }}
            <br />
            <small class="danger">仅剩 {{ g.stock }} 件</small>
          </div>
          <router-link
            v-if="auth.hasPermission('purchase:manage')"
            class="chip"
            :to="{ path: '/admin/purchase', query: { goodsId: g.id, name: g.name } }"
          >
            采购入库
          </router-link>
        </div>
        <el-empty v-if="!data.lowStockGoods.length" description="暂无低库存预警" />
      </section>
    </div>
  </div>
  <div v-else class="panel" v-loading="pending">
    <el-empty v-if="!pending" description="经营数据加载失败" />
  </div>
</template>
<style scoped>
.summary {
  gap: 24px;
  font-size: 14px;
  color: var(--tcm-secondary);
}
.metrics {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}
.metrics .panel {
  padding: 18px;
}
.metrics strong {
  display: block;
  color: var(--tcm-primary);
  font-size: clamp(19px, 1.55vw, 28px);
  margin-top: 6px;
  overflow-wrap: anywhere;
}
.metrics section:first-child {
  background: var(--tcm-primary);
}
.metrics section:first-child :is(strong, small) {
  color: #fff9e9;
}
.metrics section:nth-last-child(-n + 2) strong {
  color: var(--tcm-accent);
}
.chart {
  height: 300px;
}
.charts {
  grid-template-columns: 1.4fr 1fr;
}
h3 {
  margin-bottom: 16px;
}
.thumb {
  width: 46px;
  height: 46px;
}
@media (max-width: 1450px) {
  .metrics {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 1040px) {
  .charts {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 650px) {
  .metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .metrics .panel {
    padding: 12px;
  }
}
</style>
