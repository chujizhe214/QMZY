<script setup>
import { computed } from 'vue'
import { canEdit } from '@/store'
import { displayTime } from '@/lib/format'
import AgentReply from './AgentReply.vue'

const props = defineProps({ answer: { type: Object, required: true } })
const emit = defineEmits(['use-draft', 'progress'])

const canUseDraft = computed(() => canEdit()
  && props.answer.outcome === '已回答'
  && props.answer.task === '优化计划'
  && String(props.answer.reply || '').includes('\n\n循证初稿\n标题｜'))
</script>

<template>
  <div class="agent-result">
    <span class="status-pill" :class="answer.outcome === '已回答' ? 'success' : 'warning'">{{ answer.outcome }}</span>
    <AgentReply :text="answer.reply" @progress="emit('progress')" />
    <div class="agent-answer-details">
      <details v-if="answer.evidence && answer.evidence.length">
        <summary>查看 {{ answer.evidence.length }} 项回答依据</summary>
        <ul>
          <li v-for="item in answer.evidence" :key="`${item.source}-${item.id}`">
            <strong>{{ item.source }} #{{ item.id }} · {{ item.title }}</strong>
            <p>{{ item.excerpt }}</p>
            <a v-if="/^https:\/\//i.test(item.url || '')" :href="item.url" target="_blank" rel="noopener noreferrer">查看来源</a>
          </li>
        </ul>
      </details>
      <button v-if="canUseDraft" class="button agent-knowledge-prompt" type="button" @click="emit('use-draft', answer.id)">
        保存为草稿
      </button>
      <p class="form-help">对话 #{{ answer.id }} · {{ answer.task }} · {{ displayTime(answer.createdAt) }}</p>
    </div>
  </div>
</template>
