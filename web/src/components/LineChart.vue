<script setup>
import { computed } from 'vue'

let sequence = 0

const props = defineProps({
  series: { type: Array, required: true },
  labels: {
    type: Array,
    default: () => ['10/19', '10/23', '10/27', '10/31', '11/04', '11/08', '11/12', '11/17']
  },
  max: { type: Number, default: 100 }
})

const W = 720
const H = 250
const L = 38
const R = 14
const T = 14
const B = 30
const pw = W - L - R
const ph = H - T - B
const gradientId = `chart-${++sequence}`

const xOf = index => L + pw * index / (props.labels.length - 1)
const yOf = value => T + ph - (value / props.max) * ph

const gridLines = computed(() => Array.from({ length: 5 }, (_, index) => ({
  y: T + ph * index / 4,
  label: Math.round(props.max - (props.max * index / 4))
})))

const lines = computed(() => props.series.map((item, seriesIndex) => {
  const points = item.data.map((value, index) => [xOf(index), yOf(value)])
  const path = points.map((point, index) => `${index ? 'L' : 'M'}${point[0].toFixed(1)},${point[1].toFixed(1)}`).join(' ')
  return {
    color: item.color,
    width: seriesIndex === 0 ? 2.5 : 1.8,
    path,
    area: seriesIndex === 0
      ? `${path} L${points[points.length - 1][0]},${T + ph} L${points[0][0]},${T + ph}Z`
      : '',
    dots: points.filter((point, index) => index === points.length - 1 || (seriesIndex === 0 && index % 2 === 0))
      .map(point => ({ x: point[0], y: point[1], r: point[0] === points[points.length - 1][0] ? 3.5 : 2.5 }))
  }
}))

const zones = computed(() => props.labels.map((label, index) => {
  const x = xOf(index)
  const step = props.labels.length > 1 ? pw / (props.labels.length - 1) : 0
  const half = step / 2
  const tipW = 86
  return {
    label,
    x,
    x0: Math.max(L, x - half),
    x1: Math.min(W - R, x + half),
    tipW,
    tipX: Math.min(Math.max(x - tipW / 2, L), W - R - tipW),
    tipH: 20 + props.series.length * 14,
    values: props.series.map(item => item.data[index])
  }
}))
</script>

<template>
  <svg class="line-chart" :viewBox="`0 0 ${W} ${H}`" role="img" aria-label="趋势图">
    <defs>
      <linearGradient :id="gradientId" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" :stop-color="series[0].color" stop-opacity=".18" />
        <stop offset="1" :stop-color="series[0].color" stop-opacity="0" />
      </linearGradient>
    </defs>
    <g v-for="line in gridLines" :key="line.label">
      <line :x1="L" :y1="line.y" :x2="W - R" :y2="line.y" stroke="#e8eaed" />
      <text :x="L - 9" :y="line.y + 3" text-anchor="end" font-size="9" fill="#80868b">{{ line.label }}</text>
    </g>
    <text v-for="(label, index) in labels" :key="label" :x="xOf(index)" :y="H - 8"
          text-anchor="middle" font-size="9" fill="#80868b">{{ label }}</text>

    <g v-for="(line, index) in lines" :key="`line-${index}`">
      <path v-if="line.area" :d="line.area" :fill="`url(#${gradientId})`" />
      <path :d="line.path" fill="none" :stroke="line.color" :stroke-width="line.width"
            stroke-linecap="round" stroke-linejoin="round" />
      <circle v-for="(dot, dotIndex) in line.dots" :key="dotIndex" :cx="dot.x" :cy="dot.y" :r="dot.r"
              fill="#fff" :stroke="line.color" stroke-width="2" />
    </g>

    <g v-for="zone in zones" :key="`zone-${zone.label}`" class="chart-hover">
      <rect :x="zone.x0" :y="T" :width="zone.x1 - zone.x0" :height="ph" fill="transparent" />
      <line class="chart-guide" :x1="zone.x" :y1="T" :x2="zone.x" :y2="T + ph"
            stroke="#9aa0a6" stroke-width="1" stroke-dasharray="3 3" />
      <g class="chart-tip">
        <rect :x="zone.tipX" :y="T + 2" :width="zone.tipW" :height="zone.tipH" rx="6" fill="#202124" />
        <text :x="zone.tipX + 10" :y="T + 16" font-size="9" fill="#bdc1c6">{{ zone.label }}</text>
        <g v-for="(value, seriesIndex) in zone.values" :key="seriesIndex">
          <circle :cx="zone.tipX + 13" :cy="T + 26.5 + seriesIndex * 14" r="2.5" :fill="series[seriesIndex].color" />
          <text :x="zone.tipX + 20" :y="T + 29 + seriesIndex * 14" font-size="9.5" fill="#ffffff">{{ value }}</text>
        </g>
      </g>
    </g>
  </svg>
</template>
