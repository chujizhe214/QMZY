<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { routeAllowed, state } from '@/store'
import { navSections } from '@/lib/nav'
import { openModal } from '@/ui'
import BrandSwitcherModal from './modals/BrandSwitcherModal.vue'
import CreditsModal from './modals/CreditsModal.vue'
import ProfileModal from './modals/ProfileModal.vue'
import Icon from './Icon.vue'

defineProps({ open: { type: Boolean, default: false } })
const emit = defineEmits(['close'])

const route = useRoute()
const router = useRouter()

// 余额展示：在线模式显示账户真实余额，离线演示保留样例数字
const credits = computed(() => state.credits)
const creditBalance = computed(() => Number(credits.value?.balance ?? 0))
const creditInitial = computed(() => Number(credits.value?.initialBalance ?? 10000) || 1)
const creditPercent = computed(() =>
  Math.max(0, Math.min(100, Math.round(creditBalance.value * 100 / creditInitial.value))))

const roleLabel = computed(() => {
  if (state.demo) return '品牌运营管理员（演示）'
  return state.user?.role === 'OPERATOR' ? '品牌运营管理员' : '内容编辑'
})

const visibleSections = computed(() => navSections
  .map(section => ({ ...section, items: section.items.filter(item => routeAllowed(item[0])) }))
  .filter(section => section.items.length))

const usagePercent = 72.4

function go(name) {
  emit('close')
  if (route.name !== name) router.push({ name })
}
</script>

<template>
  <aside class="sidebar" :class="{ open }" aria-label="主导航">
    <div class="brand-logo">
      <div class="logo-mark" aria-hidden="true"><span /><span /><span /></div>
      <div><strong>透镜 <em>GEO</em></strong><small>生成式引擎优化平台</small></div>
    </div>

    <div class="workspace-switch" role="button" tabindex="0" aria-label="切换品牌工作台"
         @click="openModal(BrandSwitcherModal)" @keydown.enter.prevent="openModal(BrandSwitcherModal)"
         @keydown.space.prevent="openModal(BrandSwitcherModal)">
      <div class="brand-avatar" :style="{ background: state.brand?.color, color: state.brand?.ink }">
        {{ state.brand?.avatar }}
      </div>
      <div class="workspace-copy"><small>当前品牌工作台</small><strong>{{ state.brand?.name }}</strong></div>
      <Icon name="chevrons" />
    </div>

    <nav id="main-nav">
      <div v-for="section in visibleSections" :key="section.label" class="nav-section">
        <div class="nav-label">{{ section.label }}</div>
        <button v-for="item in section.items" :key="item[0]" class="nav-item"
                :class="{ active: route.name === item[0] }" type="button" @click="go(item[0])">
          <Icon :name="item[1]" /><span class="nav-text">{{ item[2] }}</span>
        </button>
      </div>
    </nav>

    <div class="sidebar-bottom">
      <div class="usage-card">
        <div class="usage-title"><span>{{ state.demo ? '专业版' : '积分钱包' }}</span><small>{{ state.demo ? '本月额度' : '按次计费' }}</small></div>
        <div class="usage-value">
          <template v-if="state.demo"><strong>7,240</strong><span>/ 10,000 积分</span></template>
          <template v-else><strong>{{ creditBalance.toLocaleString('zh-CN') }}</strong><span>/ {{ creditInitial.toLocaleString('zh-CN') }} 积分</span></template>
        </div>
        <div v-if="state.demo" class="progress-track"><i :style="{ width: usagePercent + '%' }" /></div>
        <div v-else class="progress-track"><i :style="{ width: creditPercent + '%' }" /></div>
        <button v-if="state.demo" class="text-button" type="button" @click="openModal(ProfileModal, { kind: 'upgrade' })">升级企业版 <span>→</span></button>
        <button v-else class="text-button" type="button" @click="openModal(CreditsModal)">查看消耗明细 <span>→</span></button>
      </div>
      <button class="user-card" type="button" @click="openModal(ProfileModal)">
        <span class="user-avatar">{{ (state.user?.displayName || '林').slice(0, 1) }}</span>
        <span><strong>{{ state.user?.displayName || '林晓' }}</strong><small>{{ roleLabel }}</small></span>
        <i><Icon name="more" /></i>
      </button>
    </div>
  </aside>
</template>
