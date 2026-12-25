<script setup>
import { ref } from 'vue'
import { usePage } from '../../utils/admin'
import { adminReviews, deleteReview, replyReview } from '../../api/review'
import { confirmAction } from '../../utils/actions'
import { dateTime } from '../../utils/mall'
const filters = ref({}),
  reply = ref(''),
  target = ref(),
  show = ref(false)
const { rows, total, page, loading, load } = usePage(adminReviews, filters)
function edit(row) {
  target.value = row.id
  reply.value = row.reply || ''
  show.value = true
}
async function save() {
  await replyReview(target.value, reply.value)
  show.value = false
  await load()
}
async function remove(row) {
  if (!(await confirmAction('将隐藏该评价，并重新计算商品评分。确认删除？'))) return
  await deleteReview(row.id)
  await load()
}
</script>
<template>
  <div class="panel stack">
    <form class="toolbar" @submit.prevent="load(1)">
      <el-input v-model.trim="filters.keyword" maxlength="100" placeholder="搜索评价、用户或商品" clearable />
      <el-button type="primary" native-type="submit">查询</el-button>
    </form>
    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="goodsName" label="商品" min-width="150" />
      <el-table-column label="用户" prop="username" min-width="110" />
      <el-table-column label="评价与回复" min-width="300">
        <template #default="{ row }">
          <el-rate :model-value="row.rating" disabled />
          <p class="prose">{{ row.content }}</p>
          <p v-if="row.reply" class="green prose">商家回复　{{ row.reply }}</p>
          <small>{{ dateTime(row.createTime) }}</small>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170">
        <template #default="{ row }">
          <div class="row">
            <el-button link type="primary" @click="edit(row)">商家回复</el-button>
            <el-button link type="danger" @click="remove(row)">隐藏 / 删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      :total="total"
      :current-page="page"
      layout="total,prev,pager,next"
      @current-change="load"
    />
    <el-dialog v-model="show" title="商家回复" width="460px">
      <el-input type="textarea" :rows="5" v-model.trim="reply" maxlength="2000" />
      <template #footer>
        <el-button type="primary" :disabled="!reply" @click="save">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>
