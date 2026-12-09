<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({ text: { type: String, default: '' } })
const emit = defineEmits(['progress', 'done'])

/**
 * 流式呈现：文字按节奏逐步出现，观感接近在线大模型，但节奏更快。
 * - 总时长按字数计算（每字 3ms），并夹在 260–1400ms 之间
 * - 用 ease-out 让开头快、结尾稳，避免"均匀打字"的机械感
 * - 结束后移除光标
 * 后端本身 20 毫秒就返回，这里只是呈现节奏，不增加真实等待。
 */
const shown = ref(0)
const streaming = ref(false)
const chars = computed(() => Array.from(props.text || ''))
const paragraphs = computed(() =>
  chars.value.slice(0, shown.value).join('').split(/\n+/).filter(line => line.trim())
)
let frame = null

onMounted(() => {
  const total = chars.value.length
  if (!total) return
  if (matchMedia('(prefers-reduced-motion: reduce)').matches) {
    shown.value = total
    return
  }
  const duration = Math.min(1400, Math.max(260, total * 3))
  const started = performance.now()
  streaming.value = true
  const step = now => {
    const t = Math.min(1, (now - started) / duration)
    const eased = 1 - Math.pow(1 - t, 1.6)
    shown.value = Math.max(2, Math.ceil(eased * total))
    emit('progress')
    if (t < 1) {
      frame = requestAnimationFrame(step)
    } else {
      shown.value = total
      streaming.value = false
      emit('done')
    }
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
    <span v-if="streaming" class="agent-cursor" aria-hidden="true" />
  </div>
</template>
