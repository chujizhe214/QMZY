<script setup>
import { closeModal } from '@/ui'
import { displayTime, textLines } from '@/lib/format'
import ModalShell from '../ModalShell.vue'

defineProps({ records: { type: Array, default: () => [] } })
</script>

<template>
  <ModalShell title="对话记录" subtitle="当前账号在此品牌最近的 20 次对话" wide>
    <details v-for="item in records" :key="item.id" class="evidence-card">
      <summary>{{ item.prompt }} · {{ displayTime(item.createdAt) }}</summary>
      <span class="status-pill" :class="item.outcome === '已回答' ? 'success' : 'warning'">{{ item.outcome }}</span>
      <p v-for="(line, index) in textLines(item.reply)" :key="index">{{ line }}</p>
    </details>
    <p v-if="!records.length">当前品牌暂无对话记录。</p>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
