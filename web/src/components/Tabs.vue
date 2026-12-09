<script setup>
defineProps({
  items: { type: Array, required: true },
  modelValue: { type: String, default: '' }
})
defineEmits(['update:modelValue'])
</script>

<template>
  <div class="tabs">
    <button v-for="item in items" :key="item" class="tab" :class="{ active: item === modelValue }"
            type="button" @click="$emit('update:modelValue', item)">{{ item }}</button>
  </div>
</template>
