<script setup>
import { onMounted, reactive, ref } from 'vue'
import { apiCall } from '@/api'
import { refreshOverview, state } from '@/store'
import { closeModal, toast } from '@/ui'
import ModalShell from '../ModalShell.vue'

const engines = ref([])
const keys = reactive({})
const loading = ref(true)

async function load() {
  loading.value = true
  try {
    engines.value = await apiCall('/api/engines')
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    loading.value = false
  }
}

async function save(engine) {
  const value = String(keys[engine.id] || '').trim()
  keys[engine.id] = ''
  if (!value) { toast('请先粘贴密钥', 'error'); return }
  if (value.length < 16) { toast('密钥长度不对，请确认复制完整', 'error'); return }
  try {
    const saved = await apiCall(`/api/engines/${engine.id}/key`, {
      method: 'POST',
      body: JSON.stringify({ apiKey: value })
    })
    toast(`已保存，掩码 ${saved.masked}`)
    await load()
    await refreshOverview(true)
  } catch (error) {
    toast(error.message, 'error')
  }
}

async function verify(engine) {
  try {
    toast('正在用当前密钥发一次最小请求…')
    const result = await apiCall(`/api/engines/${engine.id}/verify`, { method: 'POST' })
    if (result.ok) toast(`连通正常：${result.latencyMs}ms，模型回复「${result.reply || ''}」`)
    else toast(`连通失败：${result.error || '未知错误'}`, 'error')
  } catch (error) {
    toast(error.message, 'error')
  }
}

async function clear(engine) {
  try {
    await apiCall(`/api/engines/${engine.id}/key`, { method: 'DELETE' })
    toast('已清除本机保存的密钥')
    await load()
  } catch (error) {
    toast(error.message, 'error')
  }
}

onMounted(() => {
  if (state.demo) { loading.value = false; return }
  load()
})
</script>

<template>
  <ModalShell title="引擎接入配置" wide
              subtitle="密钥只写入本机文件：不入库、不进仓库、不进日志。保存后输入框立即清空，接口只回传掩码。">
    <p v-if="state.demo" class="form-help" style="line-height:1.9">
      离线界面演示没有后端，无法保存密钥。用后端地址登录后可在这里接入 DeepSeek、通义千问等引擎。
    </p>
    <p v-else-if="loading" class="form-help">正在读取引擎列表…</p>
    <template v-else>
      <div v-for="engine in engines" :key="engine.id" style="padding:14px 0;border-bottom:1px solid #eceef5">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:12px">
          <div>
            <strong>{{ engine.name }}</strong>
            <small class="form-help" style="display:block">
              {{ engine.model || '未指定模型' }} · {{ engine.search ? '支持联网检索，可返回引用源' : '不返回引用源' }}
              · 来源 {{ engine.keySource === 'local' ? '本机密钥文件' : engine.keySource === 'config' ? '环境变量' : '—' }}
            </small>
          </div>
          <div>
            <span v-if="engine.configured" class="status-pill success">已接入 {{ engine.masked || '' }}</span>
            <span v-else class="status-pill neutral">未配置</span>
          </div>
        </div>
        <div style="display:flex;gap:8px;align-items:center;margin-top:10px">
          <input v-model="keys[engine.id]" class="input" type="password"
                 :placeholder="engine.configured ? '替换为新密钥' : '粘贴 API Key'"
                 autocomplete="new-password" spellcheck="false" style="flex:1">
          <button class="button small primary" type="button" @click="save(engine)">保存</button>
          <button v-if="engine.configured" class="button small" type="button" @click="verify(engine)">测试连通</button>
          <button v-if="engine.keySource === 'local'" class="button small" type="button" @click="clear(engine)">清除</button>
        </div>
      </div>
      <p class="form-help" style="margin-top:14px">
        DeepSeek 的 API 不返回引用源，所以引用源构成会为空；换用通义千问并开启 enable_search 后，search_info 会自动落库为引用源。
      </p>
    </template>
    <template #footer>
      <button class="button" type="button" @click="closeModal">关闭</button>
    </template>
  </ModalShell>
</template>
