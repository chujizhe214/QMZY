<script setup>
import { closeModal } from '@/ui'
import { displayTime, textLines } from '@/lib/format'
import ModalShell from '../ModalShell.vue'

defineProps({
  items: { type: Array, default: () => [] }
})
</script>

<template>
  <ModalShell title="监控问题原始回答" wide>
    <details v-for="item in items" :key="item.id" class="evidence-card">
      <summary>#{{ item.id }} · {{ item.engine }} · {{ item.model }} · {{ displayTime(item.collectedAt) }}</summary>
      <p v-if="item.error">{{ item.error }}</p>
      <template v-else>
        <p v-for="(line, index) in textLines(item.answer)" :key="index">{{ line }}</p>
      </template>
      <template v-if="item.citations && item.citations.length">
        <p>记录到 {{ item.citations.length }} 个引用链接</p>
        <p v-for="ref in item.citations" :key="ref.url">{{ ref.url }}</p>
      </template>
    </details>
    <p v-if="!items.length">当前问题暂无采集记录。</p>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
