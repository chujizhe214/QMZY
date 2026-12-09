<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { closeModal } from '@/ui'
import { routeAllowed } from '@/store'
import { navSections, routeMeta } from '@/lib/nav'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

const router = useRouter()
const query = ref('')

const glyphOf = route => navSections.flatMap(section => section.items).find(item => item[0] === route)?.[1] || 'dashboard'

const items = computed(() => {
  const q = query.value.trim().toLowerCase()
  return Object.entries(routeMeta)
    .filter(([route]) => routeAllowed(route))
    .filter(([, meta]) => !q || meta[1].toLowerCase().includes(q) || meta[0].toLowerCase().includes(q))
})

function go(route) {
  closeModal()
  router.push({ name: route })
}
</script>

<template>
  <ModalShell title="全局搜索">
    <div class="command-search">
      <span><Icon name="search" /></span>
      <input v-model="query" class="input" data-search-row placeholder="搜索功能…" aria-label="搜索功能" autocomplete="off">
    </div>
    <div class="command-results">
      <button v-for="[route, meta] in items" :key="route" class="command-item" type="button" @click="go(route)">
        <span class="metric-icon purple"><Icon :name="glyphOf(route)" /></span>
        <span><strong>{{ meta[1] }}</strong><small>{{ meta[0] }}</small></span>
        <small>跳转</small>
      </button>
      <p v-if="!items.length" class="form-help">没有匹配的功能。</p>
    </div>
  </ModalShell>
</template>
