<script setup>
defineProps({
  title: { type: String, default: '' },
  desc: { type: String, default: '' }
})
</script>

<template>
  <div class="page-heading">
    <div>
      <h1>{{ title }}</h1>
      <p>{{ desc }}</p>
    </div>
    <div class="page-actions"><slot /></div>
  </div>
</template>
