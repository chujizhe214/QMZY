<script setup>
import { ref } from 'vue'
import { reviewArticle } from '@/store'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'

const props = defineProps({ doc: { type: Object, required: true } })
const result = ref('approve')
const note = ref('')
const busy = ref(false)

async function confirm() {
  if (result.value === 'return' && !note.value.trim()) {
    toast('退回时请填写审核意见', 'error')
    return
  }
  busy.value = true
  try {
    await reviewArticle(props.doc, result.value === 'approve', note.value.trim())
    closeModal()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <ModalShell title="审核稿件" :subtitle="doc.title">
    <div class="form-group">
      <label class="form-label" for="review-result">审核结果</label>
      <select id="review-result" v-model="result" class="select">
        <option value="approve">通过</option>
        <option value="return">退回修改</option>
      </select>
    </div>
    <label class="form-label" for="review-note">审核意见（退回时必填）</label>
    <textarea id="review-note" v-model="note" class="textarea" maxlength="500" rows="4" />
    <template #footer>
      <button class="button" type="button" @click="closeModal">取消</button>
      <button class="button primary" type="button" :disabled="busy" @click="confirm">确认审核结果</button>
    </template>
  </ModalShell>
</template>
