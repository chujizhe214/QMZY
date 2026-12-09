<script setup>
import { closeModal } from '@/ui'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

defineProps({
  title: { type: String, default: '' },
  message: { type: String, default: '' }
})
</script>

<template>
  <ModalShell :title="title">
    <div class="empty-state" style="padding:22px">
      <Icon name="info" :size="30" />
      <h3>{{ title }}</h3>
      <p style="line-height:1.8">{{ message }}</p>
    </div>
    <template #footer>
      <button class="button primary" type="button" @click="closeModal">知道了</button>
    </template>
  </ModalShell>
</template>
