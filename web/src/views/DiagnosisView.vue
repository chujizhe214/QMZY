<script setup>
import { ref } from 'vue'
import { openModal } from '@/ui'
import PageHeading from '@/components/PageHeading.vue'
import Icon from '@/components/Icon.vue'
import DiagnosisResultModal from '@/components/modals/DiagnosisResultModal.vue'

const engines = ['豆包', 'DeepSeek', '腾讯元宝', '通义千问', '文心一言']
const selected = ref([...engines])
const brand = ref('澄光生物')
const industry = ref('美妆个护')
const competitor = ref('澜汐 LANXI')
const questions = ref('敏感肌修护精华怎么选？\n皮肤屏障受损用什么护肤品？\n换季泛红精华推荐')

const features = [
  ['eye', 'AI 可见性与平均排名', '品牌提及率、首位与 TOP3 推荐率'],
  ['link', '引用源与话语权阵地', '高权重信源、内容缺口与原始快照'],
  ['users', '竞品差距与卡位格局', '同榜对比、竞品内容策略与信源依赖'],
  ['insight', '可执行的优化建议', '按优先级输出内容、信源与复测建议']
]

function start() {
  openModal(DiagnosisResultModal, { brand: brand.value.trim() || '未命名品牌' })
}
</script>

<template>
  <PageHeading title="品牌单次诊断" desc="按需对任意品牌即时生成完整 AI 诊断报告，适合新品摸底与提案场景。">
    <span class="demo-note"><Icon name="info" />无需订阅，按次积分计费</span>
  </PageHeading>

  <div class="diagnosis-layout">
    <section class="card diagnosis-form">
      <h2>创建诊断任务</h2>
      <p>完成 3 步配置，约 10 分钟生成首份诊断报告</p>

      <div class="form-group">
        <label class="form-label">01 · 品牌信息</label>
        <input v-model="brand" class="input" placeholder="输入品牌名称">
        <div class="form-row" style="margin-top:9px">
          <select v-model="industry" class="select">
            <option>美妆个护</option><option>智能家居</option><option>母婴生活</option><option>食品饮料</option>
          </select>
          <input v-model="competitor" class="input" placeholder="竞品（选填）">
        </div>
      </div>

      <div class="form-group">
        <label class="form-label">02 · 监测范围 <small>已选 {{ selected.length }} 个引擎</small></label>
        <div class="check-grid">
          <label v-for="engine in engines" :key="engine" class="check-card">
            <input v-model="selected" class="checkbox" type="checkbox" :value="engine">{{ engine }}
          </label>
        </div>
        <div class="segmented mt-16"><button class="active" type="button">网页端 + APP 端</button><button type="button">仅网页端</button></div>
      </div>

      <div class="form-group">
        <label class="form-label">03 · 诊断问题 <small>每行 1 个</small></label>
        <textarea v-model="questions" class="textarea" rows="4" />
        <div class="form-help">留空可由 Agent 根据行业自动挖掘 20 个典型问题</div>
      </div>

      <button class="button primary large" style="width:100%" type="button" @click="start">
        <Icon name="scan" />开始诊断 · 200 积分
      </button>
      <p class="form-help" style="text-align:center">诊断结果为原型模拟，不产生真实引擎调用</p>
    </section>

    <section class="card diagnosis-preview">
      <h2>一份报告，看清品牌在 AI 中的真实处境</h2>
      <p>基于中立账号真实提问，跨引擎、跨终端生成可溯源的品牌诊断。</p>
      <div v-for="feature in features" :key="feature[1]" class="diagnosis-feature">
        <span><Icon :name="feature[0]" /></span>
        <div><strong>{{ feature[1] }}</strong><small>{{ feature[2] }}</small></div>
      </div>
      <div class="diagnosis-price">
        <span>单次诊断包含 5 引擎 × 2 终端<br>报告与原始快照支持导出</span>
        <strong>200 <small style="font-size:10px">积分</small></strong>
      </div>
    </section>
  </div>
</template>
