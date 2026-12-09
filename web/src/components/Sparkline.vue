<script setup>
import { computed } from 'vue'

const props = defineProps({
  values: { type: Array, default: () => [] },
  color: { type: String, default: '#1a73e8' }
})

const geo = computed(() => {
  const values = props.values
  if (!Array.isArray(values) || values.length < 2) return null
  const w = 76
  const h = 34
  const min = Math.min(...values)
  const max = Math.max(...values)
  const range = max - min || 1
  const points = values.map((value, index) => [
    index * w / (values.length - 1),
    h - 3 - (value - min) / range * (h - 8)
  ])
  return {
    w, h,
    points: points.map(point => `${point[0]},${point[1]}`).join(' '),
    last: { x: w, y: points[points.length - 1][1] }
  }
})
</script>

<template>
  <svg v-if="geo" class="sparkline" :viewBox="`0 0 ${geo.w} ${geo.h}`">
    <polyline :points="geo.points" fill="none" :stroke="color" stroke-width="2"
              stroke-linecap="round" stroke-linejoin="round" />
    <circle :cx="geo.last.x" :cy="geo.last.y" r="2.5" :fill="color" />
  </svg>
</template>
