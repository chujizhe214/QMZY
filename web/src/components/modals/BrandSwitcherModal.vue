<script setup>
import { closeModal } from '@/ui'
import { openBrand, state } from '@/store'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

async function choose(brand) {
  if (brand.id === state.brand?.id) { closeModal(); return }
  try {
    await openBrand(brand)
    closeModal()
  } catch (error) {
    /* 失败提示由 api 层统一 toast */
    console.error(error)
  }
}
</script>

<template>
  <ModalShell title="切换品牌工作台">
    <div class="brand-options">
      <button v-for="brand in state.brands" :key="brand.id" class="brand-option"
              :class="{ active: brand.name === state.brand?.name }" type="button" @click="choose(brand)">
        <span class="brand-avatar" :style="{ background: brand.color, color: brand.ink }">{{ brand.avatar }}</span>
        <span><strong>{{ brand.name }}</strong><small>{{ brand.industry }} · 独立工作台</small></span>
        <Icon :name="brand.name === state.brand?.name ? 'check' : 'chevron'" />
      </button>
    </div>
  </ModalShell>
</template>
