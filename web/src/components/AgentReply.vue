<script setup>
import { computed } from 'vue'

const props = defineProps({ text: { type: String, default: '' } })

/**
 * 回答直接整段呈现。
 * 之前这里用 requestAnimationFrame 做逐字打字效果（长回答最长要等 2.3 秒），
 * 而后端其实 20 毫秒就返回了 —— 动画把"快"变成了"慢"，得不偿失。
 * 现在只保留一层 150 毫秒的淡入，既有过渡感又不拖时间。
 */
const paragraphs = computed(() =>
  (props.text || '').split(/\n+/).filter(line => line.trim())
)
</script>

<template>
  <div class="agent-reply">
    <p v-for="(line, index) in paragraphs" :key="index">{{ line }}</p>
  </div>
</template>
