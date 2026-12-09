<script setup>
import { modal } from '@/ui'
</script>

<template>
  <component :is="modal.component" v-if="modal" v-bind="modal.props" />
</template>
