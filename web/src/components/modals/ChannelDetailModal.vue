<script setup>
import { closeModal } from '@/ui'
import { money } from '@/lib/format'
import ModalShell from '../ModalShell.vue'

defineProps({ channel: { type: Object, required: true } })
</script>

<template>
  <ModalShell :title="`${channel.name} · 渠道表现`" subtitle="近 30 天 AI 引用与发布数据">
    <div class="grid grid-3">
      <div class="metric-card" style="background:var(--surface-soft)">
        <small class="muted">AI 引用</small>
        <div class="metric-value" style="margin-top:8px">{{ channel.citations }}<small>次</small></div>
      </div>
      <div class="metric-card" style="background:var(--surface-soft)">
        <small class="muted">出稿率</small>
        <div class="metric-value" style="margin-top:8px">{{ channel.rate }}</div>
      </div>
      <div class="metric-card" style="background:var(--surface-soft)">
        <small class="muted">单篇价格</small>
        <div class="metric-value" style="margin-top:8px">¥{{ money(channel.price) }}</div>
      </div>
    </div>
    <div class="evidence-card">
      <strong>渠道说明</strong>
      <p>
        收录引擎：{{ channel.engines.join('、') || '—' }}。渠道指标与报价当前来自平台渠道目录，
        不代表已针对本品做过投放验证；创建工单只登记内部发布流程，不等同于 AI 已引用。
      </p>
    </div>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
