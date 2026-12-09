<script setup>
import { useRouter } from 'vue-router'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

const router = useRouter()

const go = route => {
  closeModal()
  if (route) router.push({ name: route })
}

const markAllRead = () => {
  closeModal()
  toast('所有通知已标为已读')
}
</script>

<template>
  <ModalShell title="通知中心" subtitle="3 条未读消息">
    <div class="notification-item">
      <span style="background:var(--red-soft);color:var(--red)"><Icon name="alert" /></span>
      <div>
        <strong>DeepSeek 排名异常提醒</strong>
        <p>“敏感肌精华怎么选”平均排名下降 2 位，Agent 已完成初步诊断。</p>
        <small>10 分钟前</small>
        <button class="table-action" style="display:block" type="button" @click="go('insights')">查看诊断 →</button>
      </div>
    </div>
    <div class="notification-item">
      <span style="background:var(--primary-soft);color:var(--primary)"><Icon name="link" /></span>
      <div>
        <strong>稿件获得 12 次新增引用</strong>
        <p>《神经酰胺与屏障脂质》被 DeepSeek 和豆包新增引用。</p>
        <small>1 小时前</small>
        <button class="table-action" style="display:block" type="button" @click="go('attribution')">查看归因 →</button>
      </div>
    </div>
    <div class="notification-item">
      <span style="background:var(--teal-soft);color:var(--teal)"><Icon name="check" /></span>
      <div>
        <strong>发布工单有更新</strong>
        <p>进入发稿页查看工单状态与已回传的发布链接。</p>
        <small>今天 08:42</small>
        <button class="table-action" style="display:block" type="button" @click="go('distribution')">查看工单 →</button>
      </div>
    </div>
    <template #footer>
      <button class="button" type="button" @click="markAllRead">全部标为已读</button>
    </template>
  </ModalShell>
</template>
