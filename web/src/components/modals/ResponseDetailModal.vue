<script setup>
import { closeModal } from '@/ui'
import { displayTime, textLines } from '@/lib/format'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

defineProps({
  item: { type: Object, required: true }
})
</script>

<template>
  <ModalShell title="原始问答与采集记录" wide
              :subtitle="`${item.engine} · ${item.model} · ${displayTime(item.collectedAt)}`">
    <div style="display:flex;align-items:center;gap:9px;margin-bottom:16px">
      <span class="status-pill" :class="item.mentioned ? 'success' : 'neutral'">
        {{ item.mentioned ? `提及 #${item.rank}` : '未提及' }}
      </span>
      <span class="status-pill" :class="item.sentiment === 'positive' ? 'success' : item.sentiment === 'negative' ? 'danger' : 'neutral'">
        {{ item.sentiment === 'positive' ? '正面' : item.sentiment === 'negative' ? '负面' : '中性' }}
      </span>
      <span class="table-sub">哈希留痕 · 可按 id 复现</span>
    </div>

    <div style="background:#f7f8fb;border-radius:11px;padding:16px">
      <div class="fake-question" style="background:#fff;padding:10px;border-radius:8px;font-size:11px;margin-bottom:13px">
        Q：{{ item.question }}
      </div>
      <p v-for="(line, index) in textLines(item.answer)" :key="index" style="font-size:11px;line-height:1.9;margin:0 0 8px;color:#465064">
        {{ line }}
      </p>
      <p v-if="!textLines(item.answer).length" class="table-sub">这条记录没有返回正文{{ item.error ? `：${item.error}` : '' }}。</p>

      <div v-if="item.citations && item.citations.length" style="border-top:1px solid var(--line);margin-top:14px;padding-top:12px">
        <small class="muted">引用来源</small>
        <div v-for="(ref, index) in item.citations" :key="ref.url" class="check-row" style="margin-top:8px">
          <Icon name="link" /><span>{{ ref.domain || ref.url }}</span><small>来源 {{ index + 1 }}</small>
        </div>
      </div>
    </div>

    <template #footer>
      <button class="button primary" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
