<script setup>
import { computed } from 'vue'
import { state } from '@/store'
import { closeModal } from '@/ui'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

const credits = computed(() => state.credits)
const balance = computed(() => Number(credits.value?.balance ?? 0))
const unitCost = computed(() => Number(credits.value?.unitCost ?? 10))
const initial = computed(() => Number(credits.value?.initialBalance ?? 10000))
const items = computed(() => credits.value?.items || [])
const used = computed(() => Math.max(0, initial.value - balance.value))
const usedPercent = computed(() => (initial.value ? Math.min(100, Math.round(used.value * 100 / initial.value)) : 0))

function time(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return '—'
  return d.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

const signed = n => (n > 0 ? `+${n}` : String(n))
const tone = n => (n > 0 ? 'positive' : 'negative')
</script>

<template>
  <ModalShell title="积分钱包" subtitle="按次计费：真实采集按「问题 × 引擎」扣费，调用失败自动退回">
    <div class="wallet-card" style="margin-bottom:16px">
      <div class="card-subtitle">当前余额</div>
      <div class="wallet-value">{{ balance.toLocaleString('zh-CN') }} <small style="font-size:12px">积分</small></div>
      <p>已使用 {{ used.toLocaleString('zh-CN') }} / 赠送 {{ initial.toLocaleString('zh-CN') }} · 单价 {{ unitCost }} 积分/次调用</p>
      <div class="progress-track" style="margin-top:10px"><i :style="{ width: usedPercent + '%' }" /></div>
    </div>

    <div class="card-subtitle" style="margin-bottom:8px">最近流水</div>
    <div class="table-wrap">
      <table>
        <thead><tr><th>时间</th><th>事由</th><th>明细</th><th>变动</th><th>余额</th></tr></thead>
        <tbody>
          <tr v-for="row in items" :key="row.id">
            <td class="muted">{{ time(row.createdAt) }}</td>
            <td><strong>{{ row.reason }}</strong></td>
            <td class="muted">{{ row.detail || '—' }}</td>
            <td :class="tone(row.delta)"><strong>{{ signed(row.delta) }}</strong></td>
            <td>{{ Number(row.balanceAfter).toLocaleString('zh-CN') }}</td>
          </tr>
          <tr v-if="!items.length"><td colspan="5" class="table-sub">还没有流水记录</td></tr>
        </tbody>
      </table>
    </div>

    <div class="risk-card" style="border-left-color:var(--primary);background:var(--primary-soft);margin-top:14px">
      <strong><Icon name="info" :size="14" /> 计费口径</strong>
      <p>一次采集消耗 = 问题条数 × 引擎个数 × {{ unitCost }} 积分。引擎调用失败的那部分会自动退回，不产生扣费。</p>
    </div>

    <template #footer>
      <button class="button primary" type="button" @click="closeModal">知道了</button>
    </template>
  </ModalShell>
</template>
