<script setup>
import { computed } from 'vue'
import Icon from './Icon.vue'
import Sparkline from './Sparkline.vue'

const props = defineProps({
  label: { type: String, default: '' },
  value: { type: [String, Number], default: '—' },
  unit: { type: String, default: '' },
  delta: { type: String, default: '' },
  iconName: { type: String, default: 'dashboard' },
  tone: { type: String, default: 'purple' },
  spark: { type: Array, default: null },
  metricKey: { type: String, default: '' }
})

const sparkColor = computed(() => ({
  teal: '#188038', orange: '#e37400', blue: '#1a73e8'
}[props.tone] || '#1a73e8'))

const deltaClass = computed(() => (
  props.delta.startsWith('+') ? 'positive' : props.delta.startsWith('-') ? 'negative' : ''
))
</script>

<template>
  <article class="card metric-card" :data-metric="metricKey || undefined">
    <div class="metric-top">
      <span>{{ label }}</span>
      <span class="metric-icon" :class="tone"><Icon :name="iconName" /></span>
    </div>
    <div class="metric-value-row">
      <div>
        <div class="metric-value">{{ value }}<small>{{ unit }}</small></div>
        <div class="metric-delta" :class="deltaClass" :style="delta ? '' : 'visibility:hidden'">
          <Icon v-if="delta.startsWith('+')" name="up" :size="11" />
          <Icon v-else-if="delta.startsWith('-')" name="down" :size="11" />
          {{ delta }}<span>较上期</span>
        </div>
      </div>
      <Sparkline v-if="spark" :values="spark" :color="sparkColor" />
    </div>
  </article>
</template>
