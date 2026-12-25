<script setup>
import { ref, onMounted, watch, computed, nextTick } from 'vue'
import { Position, Plus, Delete, ChatLineRound } from '@element-plus/icons-vue'
import { useActions, confirmAction } from '../utils/actions'
import { imagePath, money, renderMarkdown } from '../utils/mall'
defineProps({ full: Boolean })
const { ai, add } = useActions()
const input = ref(''),
  feed = ref(),
  group = ref(0)
const messages = computed(() => ai.current.messages)
const engine = computed(
  () =>
    ({ deepseek: 'DeepSeek 大模型', 'local-rag': '本地本草 RAG 引擎' })[ai.current.engine] ||
    (ai.busy ? '连接中…' : '等待提问'),
)
async function scroll() {
  await nextTick()
  if (feed.value) feed.value.scrollTop = feed.value.scrollHeight
}
onMounted(() => {
  scroll()
  return ai.loadGroups()
})
watch(() => [messages.value, messages.value.length, messages.value.at(-1)?.content, ai.busy], scroll)
function submit() {
  if (!input.value.trim() || ai.busy) return
  ai.send(input.value)
  input.value = ''
}
function keydown(e) {
  if (!e.shiftKey && !e.isComposing) {
    e.preventDefault()
    submit()
  }
}
async function clear() {
  if (await confirmAction('清空此账号在本机的全部问诊记录？')) ai.clear()
}
</script>
<template>
  <div class="chat" :class="{ full }">
    <aside>
      <el-button type="primary" :icon="Plus" @click="ai.newSession">新建问诊</el-button>
      <el-select :model-value="ai.active" class="picker" @change="ai.select" aria-label="历史会话">
        <el-option v-for="(s, i) in ai.sessions" :key="i" :label="s.title" :value="i" />
      </el-select>
      <div class="history">
        <small>历史问诊 · 仅保存在本机</small>
        <button
          v-for="(s, i) in ai.sessions"
          :key="i"
          :class="{ selected: i === ai.active }"
          @click="ai.select(i)"
        >
          <el-icon><ChatLineRound /></el-icon>
          {{ s.title }}
        </button>
      </div>
      <el-button text :icon="Delete" @click="clear">清空记录</el-button>
    </aside>
    <section class="conversation flex">
      <div class="between top">
        <b class="serif">{{ full ? '本草智能导购' : '问诊记录' }}</b>
        <span class="tag">{{ engine }}</span>
      </div>
      <div ref="feed" class="feed flex">
        <div v-if="!messages.length" class="welcome">
          <img :src="'/seal.svg'" width="50" alt="" />
          <h2>今天想了解哪味本草？</h2>
          <p class="muted">说说你的需求，或从下面的问题开始。</p>
          <div class="row wrapline groups">
            <button
              v-for="(g, i) in ai.groups"
              :key="g.title"
              class="chip"
              :class="{ active: group === i }"
              @click="group = i"
            >
              {{ g.title }}
            </button>
          </div>
          <button
            class="question between"
            v-for="q in ai.groups[group]?.questions"
            :key="q"
            @click="ai.send(q)"
          >
            {{ q }}
            <el-icon><Position /></el-icon>
          </button>
        </div>
        <article v-for="(m, i) in messages" :key="i" :class="m.role">
          <div v-if="m.role === 'user'" class="prose">{{ m.content }}</div>
          <template v-else>
            <div class="md" v-html="renderMarkdown(m.content)" />
            <small v-if="m.note" class="danger">{{ m.note }}</small>
            <small v-else-if="ai.busy && i === messages.length - 1">正在生成…</small>
            <div class="recommend row" v-for="g in m.products" :key="g.id">
              <router-link :to="'/goods/' + g.id">
                <img class="thumb" :src="imagePath(g.cover)" :alt="g.name" />
              </router-link>
              <div class="flex">
                <router-link :to="'/goods/' + g.id">
                  <b>{{ g.name }}</b>
                </router-link>
                　
                <small>{{ g.spec }} · 库存 {{ g.stock }}</small>
                <p class="muted">{{ g.effect }}</p>
                <div class="row wrapline">
                  <strong class="danger">{{ money(g.price) }}</strong>
                  <router-link class="link" :to="'/goods/' + g.id">查看详情</router-link>
                  <el-button link type="primary" :disabled="!g.stock" @click="add(g.id)">
                    加入购物车
                  </el-button>
                </div>
              </div>
            </div>
          </template>
        </article>
      </div>
      <div class="composer">
        <div class="row">
          <textarea
            v-model="input"
            rows="2"
            maxlength="1000"
            placeholder="输入问题，Shift + Enter 换行"
            @keydown.enter="keydown"
          />
          <el-button v-if="ai.busy" type="danger" plain @click="ai.stop">停止生成</el-button>
          <el-button v-else type="primary" :disabled="!input.trim()" :icon="Position" @click="submit">
            发送
          </el-button>
        </div>
        <small>{{ ai.current.disclaimer || '以上内容仅供参考，具体用药请咨询专业医师' }}。</small>
      </div>
    </section>
  </div>
</template>
<style scoped>
.chat,
.conversation {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}
aside,
.top {
  padding: 14px 18px;
  display: flex;
  align-items: center;
  gap: 8px;
}
aside {
  background: var(--tcm-bg);
}
.history {
  display: none;
}
.top {
  border-bottom: 1px solid var(--tcm-border);
}
.feed {
  overflow: auto;
  padding: 18px;
  scrollbar-width: thin;
}
.welcome {
  max-width: 630px;
  text-align: center;
  margin: 5vh auto;
}
.welcome img {
  margin: 0 auto 16px;
}
.welcome p {
  margin: 10px 0 20px;
}
.groups {
  justify-content: center;
  gap: 5px;
}
.groups button {
  font-size: 13px;
  padding: 5px 9px;
}
.question {
  width: 100%;
  border-bottom: 1px solid var(--tcm-border);
  text-align: left;
  padding: 15px 10px;
  color: var(--tcm-primary);
}
article,
.composer {
  width: min(100%, 820px);
  margin: 0 auto;
}
.user {
  text-align: right;
}
.user .prose {
  display: inline-block;
  border-radius: 18px 18px 3px 18px;
  padding: 10px 16px;
  background: var(--tcm-primary);
  color: white;
  max-width: 90%;
  text-align: left;
}
.assistant {
  padding: 16px 0 26px;
  overflow-wrap: anywhere;
}
.md {
  line-height: 1.9;
  overflow: auto;
}
.md :deep(:is(h1, h2, h3, h4)) {
  font-size: 18px;
  color: var(--tcm-primary);
  margin: 14px 0 6px;
}
.md :deep(strong) {
  color: var(--tcm-primary);
}
.md :deep(:is(ol, ul)) {
  padding-left: 24px;
}
.md :deep(hr) {
  border: 0;
  border-top: 1px solid var(--tcm-border);
}
.md :deep(p) {
  margin: 0.5em 0;
}
.md :deep(a) {
  text-decoration: underline;
}
.recommend {
  background: var(--tcm-bg);
  padding: 12px;
  border-radius: 12px;
  margin-top: 10px;
  font-size: 14px;
}
.recommend p {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin: 4px 0;
}
.composer {
  padding: 10px 16px;
  text-align: center;
}
.composer .row {
  border: 1px solid #a1b4a4;
  border-radius: 16px;
  padding: 12px;
  background: white;
  margin-bottom: 6px;
}
textarea {
  font: inherit;
  border: none;
  outline: 0;
  resize: none;
  flex: 1;
  min-width: 0;
}
@media (min-width: 800px) {
  .full {
    flex-direction: row;
  }
  .full aside {
    width: 240px;
    flex-direction: column;
    align-items: stretch;
    padding: 22px;
  }
  .full .picker {
    display: none;
  }
  .full .history {
    display: block;
    flex: 1;
    overflow: auto;
    padding-top: 20px;
  }
  .history button {
    width: 100%;
    white-space: nowrap;
    text-overflow: ellipsis;
    text-align: left;
    overflow: hidden;
    padding: 12px 8px;
    border-radius: 10px;
    font-size: 14px;
  }
  .selected {
    background: #e1e9dd;
    color: var(--tcm-primary);
  }
}
@media (max-width: 480px) {
  aside {
    padding: 10px 6px;
    gap: 4px;
  }
  aside .el-button {
    padding: 7px;
  }
  .chat small {
    font-size: 12px;
  }
  .recommend .thumb {
    width: 46px;
    height: 46px;
  }
  .feed {
    padding: 12px;
  }
}
</style>
