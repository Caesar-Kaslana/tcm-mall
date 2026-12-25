<script setup>
import AiPanel from '../../components/AiPanel.vue'
</script>
<template>
  <div class="room panel"><AiPanel full /></div>
</template>
<style scoped>
.room {
  margin: 18px 0;
  padding: 0;
  overflow: hidden;
  height: calc(100dvh - 120px);
  min-height: 480px;
}
@media (max-width: 1020px) {
  .room {
    height: calc(100dvh - 160px);
  }
}
</style>
