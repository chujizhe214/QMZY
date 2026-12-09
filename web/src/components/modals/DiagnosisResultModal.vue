<script setup>
import { onMounted, ref } from 'vue'
import { closeModal } from '@/ui'
import { useRouter } from 'vue-router'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

const props = defineProps({ brand: { type: String, default: '' } })
const router = useRouter()
const phase = ref('loading')

onMounted(() => {
  setTimeout(() => { phase.value = 'done' }, 1100)
})

function subscribe() {
  closeModal()
  router.push({ name: 'monitoring' })
}
</script>

<template>
  <ModalShell v-if="phase === 'loading'" title="正在生成品牌诊断" wide
              subtitle="中立节点正在模拟真实用户提问">
    <div class="loading-state">
      <div class="loading-spinner" />
      <h3>正在分析 {{ brand }}</h3>
      <p>并行访问 5 个 AI 引擎的网页端与 APP 端<br>原型演示将立即生成模拟结果</p>
    </div>
  </ModalShell>

  <ModalShell v-else title="单次诊断报告" subtitle="报告已生成 · 原型模拟，不产生真实调用" wide>
    <div class="report-score">
      <div class="score-ring"><span>72<small>AI 可见性</small></span></div>
      <div>
        <h3>{{ brand }} · AI 品牌诊断</h3>
        <p>5 大引擎 × 2 终端 · 诊断时间 {{ new Date().toLocaleDateString('zh-CN') }}<br>数据快照与原始引用已完成存证</p>
      </div>
    </div>
    <div class="grid grid-3">
      <div class="metric-card" style="background:var(--surface-soft)">
        <small class="muted">品牌提及率</small><div class="metric-value" style="margin-top:8px">58.6<small>%</small></div>
      </div>
      <div class="metric-card" style="background:var(--surface-soft)">
        <small class="muted">平均推荐排名</small><div class="metric-value" style="margin-top:8px">3.2<small>位</small></div>
      </div>
      <div class="metric-card" style="background:var(--surface-soft)">
        <small class="muted">有效引用源</small><div class="metric-value" style="margin-top:8px">86<small>个</small></div>
      </div>
    </div>
    <div class="risk-card" style="border-left-color:var(--orange);background:var(--orange-soft)">
      <strong>核心差距</strong>
      <p>DeepSeek 与通义千问中的权威信源覆盖不足，竞品在“成分机制”内容上的引用占比领先 18%。</p>
    </div>
    <div class="risk-card" style="border-left-color:var(--teal);background:var(--teal-soft)">
      <strong>优先建议</strong>
      <p>先补齐 2 篇成分与屏障周期科普，再通过权威媒体和问答社区建立高采信信源，7 天后复测。</p>
    </div>
    <template #footer>
      <button class="button" type="button" @click="closeModal"><Icon name="download" />导出完整报告</button>
      <button class="button primary" type="button" @click="subscribe">开启持续监测</button>
    </template>
  </ModalShell>
</template>
