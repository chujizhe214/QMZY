<script setup>
import { computed } from 'vue'
import { state } from '@/store'
import { routeMeta } from '@/lib/nav'
import { openModal } from '@/ui'
import { useRoute, useRouter } from 'vue-router'
import SearchModal from './modals/SearchModal.vue'
import NotificationsModal from './modals/NotificationsModal.vue'
import SimpleInfoModal from './modals/SimpleInfoModal.vue'
import Icon from './Icon.vue'

defineEmits(['menu'])

const route = useRoute()
const router = useRouter()

const meta = computed(() => routeMeta[route.name] || ['工作台', '品牌总览'])

const badge = computed(() => {
  if (state.demo) return { text: '离线界面演示', online: false }
  return { text: state.defenseMode ? '已连接 · 实际采集' : '已连接 · 项目演示环境', online: true }
})

const help = () => openModal(SimpleInfoModal, {
  title: '使用帮助',
  message: '从“配置监控”开始，依次体验中立监测、洞察分析、循证写作、精准发稿与效果归因。按 Ctrl / ⌘ + K 可快速搜索功能。'
})

const goOverview = () => router.push({ name: 'overview' })
</script>

<template>
  <header class="topbar">
    <div class="topbar-left">
      <button class="icon-button mobile-menu" type="button" aria-label="打开菜单" @click="$emit('menu')"><Icon name="menu" /></button>
      <div class="breadcrumb"><span>{{ meta[0] }}</span><i>/</i><strong>{{ meta[1] }}</strong></div>
    </div>
    <div class="topbar-actions">
      <button class="search-trigger" type="button" @click="openModal(SearchModal)">
        <Icon name="search" /><span>搜索功能、报告或稿件</span><kbd>⌘ K</kbd>
      </button>
      <span class="freshness"><i :style="{ background: badge.online ? '#188038' : '#c4c8d2' }" /> {{ badge.text }}</span>
      <button class="icon-button notification-button" type="button" aria-label="通知" @click="openModal(NotificationsModal)">
        <Icon name="bell" /><b>3</b>
      </button>
      <button class="help-button" type="button" aria-label="帮助" @click="help"><Icon name="help" /></button>
    </div>
  </header>
</template>
