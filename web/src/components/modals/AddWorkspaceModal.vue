<script setup>
import { reactive, ref } from 'vue'
import { createBrand } from '@/store'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'

const form = reactive({ name: '', industry: '', aliases: '', questions: '' })
const busy = ref(false)

async function create() {
  const name = form.name.trim()
  if (!name) { toast('请填写品牌名称', 'error'); return }
  busy.value = true
  try {
    await createBrand({
      name,
      industry: form.industry.trim(),
      aliases: form.aliases.trim(),
      questions: form.questions.split('\n').map(line => line.trim()).filter(Boolean)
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
  <ModalShell title="添加品牌工作台" subtitle="填写品牌信息即可创建独立数据空间，并与当前账号共享积分钱包">
    <div class="form-group">
      <label class="form-label" for="new-brand-name">品牌名称 <small>必填</small></label>
      <input id="new-brand-name" v-model="form.name" class="input" maxlength="40" placeholder="例如 薇诺娜" autocomplete="off">
      <div class="form-help">回答里出现的品牌名会按这里识别提及，重名会被拒绝</div>
    </div>
    <div class="form-row">
      <div class="form-group">
        <label class="form-label" for="new-brand-industry">所属行业</label>
        <input id="new-brand-industry" v-model="form.industry" class="input" maxlength="40" placeholder="例如 功效护肤" autocomplete="off">
      </div>
      <div class="form-group">
        <label class="form-label" for="new-brand-aliases">品牌别名 <small>选填</small></label>
        <input id="new-brand-aliases" v-model="form.aliases" class="input" maxlength="200" placeholder="薇诺娜,薇诺娜舒敏" autocomplete="off">
      </div>
    </div>
    <div class="form-group">
      <label class="form-label" for="new-brand-questions">初始监控问题 <small>每行一条，最多 100 条</small></label>
      <textarea id="new-brand-questions" v-model="form.questions" class="textarea" rows="4"
                placeholder="敏感肌精华怎么选？&#10;皮肤屏障受损用什么护肤品？" />
      <div class="form-help">留空也能创建，之后在「中立监测」里补充；填了问题就能直接发起真实采集</div>
    </div>
    <div class="risk-card" style="border-left-color:var(--primary);background:var(--primary-soft)">
      <strong>独立数据空间</strong>
      <p>新工作台的采集结果、稿件与工单与其他品牌隔离，授权只挂在当前账号下。</p>
    </div>
    <template #footer>
      <button class="button" type="button" @click="closeModal">取消</button>
      <button class="button primary" type="button" :disabled="busy" @click="create">创建并切换</button>
    </template>
  </ModalShell>
</template>
