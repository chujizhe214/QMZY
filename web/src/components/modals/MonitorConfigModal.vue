<script setup>
import { ref } from 'vue'
import { canOperate, saveQuestions, state } from '@/store'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'

const values = ref((state.questions || []).map(question => question.text).join('\n'))
const busy = ref(false)

async function save() {
  if (!canOperate()) return
  const texts = values.value.split('\n').map(line => line.trim()).filter(Boolean)
  if (!texts.length) { toast('至少填写一条问题', 'error'); return }
  busy.value = true
  try {
    await saveQuestions(texts)
    closeModal()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <ModalShell title="配置监控问题" subtitle="保留的提问沿用原有监测结果，新问题显示为待采集。">
    <label class="form-label" for="monitor-questions">监控问题集（每行一条，最多 100 条）</label>
    <textarea id="monitor-questions" v-model="values" class="textarea" rows="9" />
    <template #footer>
      <button class="button" type="button" @click="closeModal">取消</button>
      <button class="button primary" type="button" :disabled="busy" @click="save">保存问题</button>
    </template>
  </ModalShell>
</template>
