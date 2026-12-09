<script setup>
import { closeModal } from '@/ui'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

defineProps({
  evidence: { type: Array, default: () => [] }
})
</script>

<template>
  <ModalShell title="稿件依据" subtitle="保存草稿时关联的监测记录和知识条目" wide>
    <div v-if="evidence.length">
      <div v-for="item in evidence" :key="`${item.source}-${item.id}`" class="evidence-card">
        <strong>{{ item.source }} #{{ item.id }} · {{ item.title }}</strong>
        <p>{{ item.excerpt }}</p>
        <a v-if="/^https:\/\//i.test(item.url || '')" :href="item.url" target="_blank" rel="noopener noreferrer">查看来源</a>
      </div>
    </div>
    <p v-else>暂无关联依据。</p>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
