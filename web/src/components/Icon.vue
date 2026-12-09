<script setup>
import { computed } from 'vue'
import { iconPaths } from '@/lib/icons'

const props = defineProps({
  name: { type: String, default: 'dashboard' },
  size: { type: [Number, String], default: 18 }
})

const path = computed(() => iconPaths[props.name] || iconPaths.dashboard)
</script>

<template>
  <svg class="icon" :width="size" :height="size" viewBox="0 0 24 24" fill="none" stroke="currentColor"
       stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" v-html="path" />
</template>
