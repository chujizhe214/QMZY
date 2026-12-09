<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({ text: { type: String, default: '' } })

const shown = ref(0)
const chars = computed(() => Array.from(props.text || ''))
const paragraphs = computed(() => chars.value.slice(0, shown.value).join('').split(/\n+/).filter(line => line.trim()))
let frame = null

onMounted(() => {
  const total = chars.value.length
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || !total) {
    shown.value = total
    return
  }
  const duration = Math.min(2300, Math.max(360, total * 6))
  let started = null
  const step = now => {
    started ??= now
    shown.value = Math.min(total, Math.ceil((now - started) * total / duration) + 2)
    if (shown.value < total) frame = requestAnimationFrame(step)
  }
  frame = requestAnimationFrame(step)
})

onBeforeUnmount(() => {
  if (frame) cancelAnimationFrame(frame)
})
</script>

<template>
  <div class="agent-reply">
    <p v-for="(line, index) in paragraphs" :key="index">{{ line }}</p>
  </div>
</template>
