<script setup>
import { ref } from 'vue'
import { createArticle } from '@/store'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'

const title = ref('')
const busy = ref(false)

async function create() {
  const value = title.value.trim()
  if (!value) { toast('请输入稿件标题', 'error'); return }
  busy.value = true
  try {
    await createArticle(value)
    closeModal()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <ModalShell title="新建稿件">
    <label class="form-label" for="new-writing-title">稿件标题</label>
    <input id="new-writing-title" v-model="title" class="input" maxlength="150" required
           placeholder="例如 敏感肌屏障修护需要多久？">
    <p class="form-help">创建后是草稿状态，正文保存后才能提交审核。</p>
    <template #footer>
      <button class="button" type="button" @click="closeModal">取消</button>
      <button class="button primary" type="button" :disabled="busy" @click="create">创建草稿</button>
    </template>
  </ModalShell>
</template>
