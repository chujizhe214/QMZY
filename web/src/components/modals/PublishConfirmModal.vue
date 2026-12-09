<script setup>
import { computed, ref } from 'vue'
import { publish, state } from '@/store'
import { closeModal, toast } from '@/ui'
import { money } from '@/lib/format'
import ModalShell from '../ModalShell.vue'

const props = defineProps({
  channels: { type: Array, required: true }
})

const approved = computed(() => state.documents.filter(doc => doc.status === '已通过'))
const articleId = ref(approved.value[0]?.id ?? '')
const confirmed = ref(false)
const busy = ref(false)
const total = computed(() => props.channels.reduce((sum, channel) => sum + Number(channel.price || 0), 0))

async function create() {
  if (!confirmed.value || !articleId.value) return
  busy.value = true
  try {
    await publish(Number(articleId.value), props.channels.map(channel => channel.id), confirmed.value)
    closeModal()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <ModalShell title="确认创建发布工单" subtitle="工单用于内部跟踪和登记发布链接。">
    <template v-if="approved.length">
      <label class="form-label" for="publish-article">审核通过的稿件</label>
      <select id="publish-article" v-model="articleId" class="select">
        <option v-for="doc in approved" :key="doc.id" :value="doc.id">{{ doc.title }}</option>
      </select>

      <div class="evidence-card mt-16">
        <div v-for="channel in channels" :key="channel.id" class="cart-summary-row">
          <span>{{ channel.name }}</span><strong>¥{{ money(channel.price) }}</strong>
        </div>
        <div class="cart-summary-row total"><span>预计费用</span><strong>¥{{ money(total) }}</strong></div>
      </div>

      <label class="check-card">
        <input v-model="confirmed" type="checkbox" class="checkbox">
        确认稿件、渠道和预计费用
      </label>
    </template>
    <div v-else class="empty-state">
      <p>还没有审核通过的稿件。</p>
      <p class="form-help">先到「循证写作」创建稿件并完成审核，才能创建发布工单。</p>
    </div>

    <template #footer>
      <button class="button" type="button" @click="closeModal">取消</button>
      <button v-if="approved.length" class="button primary" type="button" :disabled="!confirmed || busy" @click="create">创建工单</button>
    </template>
  </ModalShell>
</template>
