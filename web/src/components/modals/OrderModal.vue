<script setup>
import { computed, ref } from 'vue'
import { resolveOrder, state } from '@/store'
import { closeModal, toast } from '@/ui'
import { displayTime, money } from '@/lib/format'
import ModalShell from '../ModalShell.vue'
import Icon from '../Icon.vue'

const props = defineProps({ order: { type: Object, required: true } })

const result = ref('register')
const url = ref('')
const note = ref('')
const confirmed = ref(false)
const busy = ref(false)

const pending = computed(() => props.order.status === '待处理')

async function submit() {
  if (!confirmed.value) return
  if (result.value === 'register' && !/^https?:\/\/\S+$/i.test(url.value.trim())) {
    toast('登记发布时请填写以 http(s):// 开头的链接', 'error')
    return
  }
  if (result.value === 'cancel' && !note.value.trim()) {
    toast('作废时请填写说明', 'error')
    return
  }
  busy.value = true
  try {
    await resolveOrder(props.order, {
      registered: result.value === 'register',
      url: url.value.trim(),
      note: note.value.trim(),
      confirmed: true
    })
    closeModal()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <ModalShell :title="pending ? '处理发布工单' : '发布工单'" :subtitle="order.code">
    <p>{{ order.channelName }} · {{ order.status }} · 预计 ¥{{ money(order.cost) }}</p>
    <p class="form-help">创建时间 {{ displayTime(order.createdAt) }} · {{ order.createdBy || '—' }}</p>

    <template v-if="!pending">
      <p v-if="order.publicationUrl && /^https?:\/\//i.test(order.publicationUrl)">
        <a class="record-link" :href="order.publicationUrl" target="_blank" rel="noopener noreferrer">{{ order.publicationUrl }}</a>
      </p>
      <p v-if="order.resolutionNote">{{ order.resolutionNote }}</p>
      <p class="form-help">处理时间 {{ displayTime(order.resolvedAt) }} · {{ order.resolvedBy || '—' }}</p>
    </template>

    <template v-else>
      <div class="form-group">
        <label class="form-label" for="order-result">处理结果</label>
        <select id="order-result" v-model="result" class="select">
          <option value="register">登记发布链接</option>
          <option value="cancel">作废工单</option>
        </select>
      </div>
      <div class="form-group">
        <label class="form-label" for="order-url">发布链接（登记时必填）</label>
        <input id="order-url" v-model="url" class="input" type="url" maxlength="2048"
               placeholder="https://example.com/article">
      </div>
      <div class="form-group">
        <label class="form-label" for="order-note">说明（作废时必填）</label>
        <textarea id="order-note" v-model="note" class="textarea" rows="3" maxlength="500" />
      </div>
      <label class="check-card">
        <input v-model="confirmed" type="checkbox" class="checkbox">确认处理结果
      </label>
    </template>

    <template #footer>
      <button class="button" type="button" @click="closeModal">{{ pending ? '关闭' : '关闭' }}</button>
      <button v-if="pending" class="button primary" type="button" :disabled="!confirmed || busy" @click="submit">
        确认处理
      </button>
    </template>
  </ModalShell>
</template>
