<script setup>
import { FullScreen } from '@element-plus/icons-vue'
import { useAiStore } from '../store'
import AiPanel from './AiPanel.vue'
const ai = useAiStore()
</script>
<template>
  <button class="pouch" aria-label="打开 AI 本草导购" @click="ai.visible = true">
    <svg
      viewBox="0 0 56 55"
      width="38"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      <path
        d="M19 17 14 6q6-4 14 0 9-5 14 0l-6 11q19 19 10 28c-6 7-30 7-36 0q-9-9 9-28zM17 16h20l12 4m-10-3 6 10"
      />
      <path d="M27 43q-1-12 10-17-1 12-10 11-8-1-9-9 9 1 9 9" />
    </svg>
    AI 导购
  </button>
  <el-drawer v-model="ai.visible" size="490px" class="ai-drawer" destroy-on-close>
    <template #header>
      <h3 class="green">本草智能导购</h3>
      <router-link to="/ai" class="row expand">
        <el-icon><FullScreen /></el-icon>
        全屏问诊
      </router-link>
    </template>
    <AiPanel />
  </el-drawer>
</template>
<style>
.pouch {
  position: fixed;
  bottom: 32px;
  right: 22px;
  color: #ffebbe;
  background: linear-gradient(150deg, #416e51, #173729);
  z-index: 30;
  display: grid;
  justify-items: center;
  box-shadow: 0 5px 20px #19342644;
  border: 2px solid #e2cb9f;
  border-radius: 40px;
  padding: 11px 10px;
  font-size: 12px;
}
.pouch:hover {
  color: white;
  transform: translateY(-3px);
}
.expand {
  margin: 0 16px 0 auto;
  font-size: 13px;
}
.ai-drawer .el-drawer__body {
  padding: 0;
  overflow: hidden;
}
@media (max-width: 720px) {
  .pouch {
    right: 10px;
    bottom: 14px;
    padding: 7px;
    font-size: 11px;
  }
  .pouch svg {
    width: 30px;
  }
}
</style>
