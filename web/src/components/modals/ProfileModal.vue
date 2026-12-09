<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { closeModal, toast } from '@/ui'
import { logout, state } from '@/store'
import ModalShell from '../ModalShell.vue'

const props = defineProps({ kind: { type: String, default: '' } })
const router = useRouter()

const title = computed(() => props.kind === 'upgrade' ? '企业版' : '账号与角色')
const isUpgrade = computed(() => props.kind === 'upgrade')

async function signOut() {
  await logout()
  closeModal()
  router.push({ name: 'overview' })
  toast('已退出登录')
}
</script>

<template>
  <ModalShell :title="title">
    <template v-if="isUpgrade">
      <p class="form-help" style="line-height:1.9">
        企业版提供高阶分析、API 对接、多品牌管理、私有化部署与 OEM 定制能力。
      </p>
    </template>
    <template v-else-if="state.online">
      <p>{{ state.user?.displayName }} · {{ state.user?.username }}</p>
      <p class="form-help">角色：{{ state.user?.role === 'OPERATOR' ? '品牌运营（可审核与发稿）' : '内容编辑（可写稿与送审）' }}</p>
    </template>
    <template v-else>
      <p class="form-help" style="line-height:1.9">当前是离线界面演示，没有后端会话。从后端地址登录后可查看账号与角色。</p>
    </template>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
      <button v-if="state.online && !isUpgrade" class="button primary" type="button" @click="signOut">退出登录</button>
    </template>
  </ModalShell>
</template>
