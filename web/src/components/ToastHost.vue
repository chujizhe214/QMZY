<script setup>
import { toasts } from '@/ui'
import Icon from './Icon.vue'
</script>

<template>
  <div class="toast-stack" aria-live="polite">
    <div v-for="item in toasts" :key="item.id" class="toast" :class="item.type"
         :style="item.leaving ? 'opacity:0;transform:translateY(8px)' : ''">
      <span><Icon :name="item.type === 'error' ? 'alert' : 'check'" :size="16" /></span>
      <div>{{ item.message }}</div>
    </div>
  </div>
</template>
