<script setup>
import { closeModal, toast } from '@/ui'
import { sendAgent } from '@/store'
import { textLines } from '@/lib/format'
import ModalShell from '../ModalShell.vue'

const props = defineProps({ entries: { type: Array, default: () => [] } })

async function ask(title) {
  closeModal()
  await sendAgent(title)
}
</script>

<template>
  <ModalShell title="品牌知识库" wide>
    <template v-if="entries.length">
      <article v-for="entry in entries" :key="entry.id" class="evidence-card">
        <h3>{{ entry.title }}</h3>
        <div>
          <p v-for="(line, index) in textLines(entry.excerpt)" :key="index">{{ line }}</p>
          <a v-if="/^https:\/\//i.test(entry.url || '')" :href="entry.url" target="_blank" rel="noopener noreferrer">查看来源</a>
        </div>
        <button class="button agent-knowledge-prompt" type="button" @click="ask(entry.title)">向智能体提问</button>
      </article>
    </template>
    <p v-else>当前品牌暂无知识条目。</p>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
