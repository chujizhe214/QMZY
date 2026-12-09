<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { closeModal } from '@/ui'
import Icon from './Icon.vue'

const props = defineProps({
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  wide: { type: Boolean, default: false }
})

const root = ref(null)

onMounted(() => {
  nextTick(() => {
    root.value?.querySelector('.modal input, .modal textarea, .modal button')?.focus()
  })
})
</script>

<template>
  <div class="modal-backdrop" @click.self="closeModal">
    <section ref="root" class="modal" :class="{ wide }" role="dialog" aria-modal="true" :aria-label="title">
      <div class="modal-header">
        <div>
          <h2>{{ title }}</h2>
          <p v-if="subtitle">{{ subtitle }}</p>
        </div>
        <button class="modal-close" type="button" aria-label="关闭" @click="closeModal"><Icon name="close" :size="15" /></button>
      </div>
      <div class="modal-body"><slot /></div>
      <div v-if="$slots.footer" class="modal-footer"><slot name="footer" /></div>
    </section>
  </div>
</template>
