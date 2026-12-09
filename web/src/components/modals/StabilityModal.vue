<script setup>
import { closeModal } from '@/ui'
import ModalShell from '../ModalShell.vue'

defineProps({
  stability: { type: Object, required: true }
})
</script>

<template>
  <ModalShell title="信源结构逐日归因" subtitle="Jaccard 集合距离与 Bray–Curtis 份额距离，按日对比" wide>
    <div class="table-wrap">
      <table>
        <thead><tr><th>日期区间</th><th>集合距离</th><th>份额距离</th><th>新增信源</th><th>流失信源</th><th>判定</th></tr></thead>
        <tbody>
          <tr v-for="(jump, index) in stability.jumps" :key="index">
            <td>{{ jump.from }} → {{ jump.to }}</td>
            <td>{{ jump.setDist.toFixed(3) }}</td>
            <td>{{ jump.weightedDist.toFixed(3) }}</td>
            <td>{{ jump.entered.length ? jump.entered.join('、') : '—' }}</td>
            <td>{{ jump.left.length ? jump.left.join('、') : '—' }}</td>
            <td>
              <span class="status-pill" :class="stability.anomaly === jump ? 'danger' : 'neutral'">
                {{ stability.anomaly === jump ? '异常' : '正常' }}
              </span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <p class="form-help" style="margin-top:12px">
      判定规则：单次份额距离超过日均两倍且大于 0.05 时标记为异常，说明信源结构发生突变而非日常波动。
    </p>
    <template #footer>
      <button class="button primary" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
