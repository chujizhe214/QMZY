<script setup>
import { reactive, ref } from 'vue'
import { addCompetitor, state } from '@/store'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'

const form = reactive({ name: '', aliases: '' })
const busy = ref(false)

const industry = state.brand?.industry || ''

async function submit() {
  const name = form.name.trim()
  if (!name) { toast('请填写品牌名称', 'error'); return }
  busy.value = true
  try {
    await addCompetitor({ name, industry, aliases: form.aliases.trim() })
    closeModal()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <ModalShell title="添加竞品品牌" subtitle="加入后，同一批 AI 回答里出现的该品牌会被统计进声量份额">
    <div class="form-group">
      <label class="form-label" for="new-competitor-name">竞品名称 <small>必填</small></label>
      <input id="new-competitor-name" v-model="form.name" class="input" maxlength="40"
             placeholder="例如 智谱 GLM" autocomplete="off">
      <div class="form-help">必须与 AI 回答里的写法一致，否则统计不到</div>
    </div>
    <div class="form-group">
      <label class="form-label" for="new-competitor-aliases">别名 <small>选填，逗号分隔</small></label>
      <input id="new-competitor-aliases" v-model="form.aliases" class="input" maxlength="200"
             placeholder="智谱,GLM,ChatGLM" autocomplete="off">
      <div class="form-help">回答里可能用简称或英文名，填上别名可避免漏计</div>
    </div>
    <div class="form-group">
      <label class="form-label">所属行业</label>
      <input class="input" :value="industry || '未填写'" readonly>
      <div class="form-help">沿用当前工作台的行业，只有同行业品牌才会进入竞争格局</div>
    </div>
    <template #footer>
      <button class="button" type="button" @click="closeModal">取消</button>
      <button class="button primary" type="button" :disabled="busy" @click="submit">加入比对</button>
    </template>
  </ModalShell>
</template>
