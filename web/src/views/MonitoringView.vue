<script setup>
import { computed, ref } from 'vue'
import { canOperate, collectResponses, runCollect, state } from '@/store'
import { openModal } from '@/ui'
import { classifyDomainType } from '@/lib/algorithms'
import { displayTime } from '@/lib/format'
import PageHeading from '@/components/PageHeading.vue'
import Tabs from '@/components/Tabs.vue'
import Icon from '@/components/Icon.vue'
import MonitorConfigModal from '@/components/modals/MonitorConfigModal.vue'
import EngineKeysModal from '@/components/modals/EngineKeysModal.vue'
import ResponsesModal from '@/components/modals/ResponsesModal.vue'
import ResponseDetailModal from '@/components/modals/ResponseDetailModal.vue'

const TABS = ['排名监测', '口碑监测', '引用源分析', '竞品监测', '过程存证']
const query = ref('')
const busyId = ref(null)

const questions = computed(() => {
  const q = query.value.trim().toLowerCase()
  return state.questions.filter(item => !q || item.text.toLowerCase().includes(q))
})

const sentiment = computed(() => state.overview?.sentiment || null)
const health = computed(() => Number((state.overview?.metrics || []).find(item => item.key === 'health')?.value) || 0)

const citationRows = computed(() => {
  const byType = new Map()
  let total = 0
  ;(state.citations.domains || []).forEach(item => {
    const type = item.channelType || classifyDomainType(item.domain)
    const count = Number(item.count) || 0
    byType.set(type, (byType.get(type) || 0) + count)
    total += count
  })
  return Array.from(byType, ([type, count]) => ({
    type, count, share: total ? Math.round(count * 1000 / total) / 10 : 0
  })).sort((a, b) => b.count - a.count)
})

const competitors = computed(() => state.overview?.competitors || [])
const responses = computed(() => state.responses.items || [])

const statusOf = question => {
  if (question.pendingCollection) return { cls: 'neutral', text: '待采集' }
  const seeds = Number(question.seedSample) || 0
  const reals = Number(question.realSample) || 0
  if (reals > 0 && seeds === 0) return { cls: 'success', text: '真实样本' }
  if (seeds > 0 && reals === 0) return { cls: 'neutral', text: '演示样本' }
  return { cls: 'warning', text: '混合样本' }
}

async function openResponses(questionId) {
  const items = await collectResponses(questionId)
  openModal(ResponsesModal, { items })
}

async function collect(questionId) {
  if (busyId.value) return
  busyId.value = questionId
  try {
    const result = await runCollect(questionId)
    if (result === 'need-key') openModal(EngineKeysModal)
  } finally {
    busyId.value = null
  }
}
</script>

<template>
  <PageHeading title="中立监测"
               desc="按品牌维护监控问题，查看每个问题的采集状态与由回答聚合出的指标。">
    <template v-if="canOperate()">
      <button class="button" type="button" @click="openModal(EngineKeysModal)"><Icon name="key" />引擎接入</button>
      <button class="button primary" type="button" @click="openModal(MonitorConfigModal)"><Icon name="plus" />配置监控</button>
    </template>
  </PageHeading>

  <div class="mt-20">
    <Tabs :items="TABS" :model-value="state.monitorTab" @update:model-value="state.monitorTab = $event" />
  </div>

  <template v-if="state.monitorTab === '排名监测'">
    <article class="card">
      <div class="card-body">
        <div class="toolbar">
          <div class="search-input">
            <Icon name="search" />
            <input v-model="query" class="input" placeholder="搜索监控问题" aria-label="搜索监控问题">
          </div>
          <div class="spacer" />
          <span class="form-help">共 {{ state.questions.length }} 条问题</span>
        </div>
        <div v-if="questions.length" class="table-wrap">
          <table>
            <thead><tr><th>问题</th><th>平均排名</th><th>提及率</th><th>TOP3 推荐率</th><th>结果状态</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="question in questions" :key="question.id">
                <td>
                  <strong class="table-title">{{ question.text }}</strong>
                  <small class="table-sub">{{ question.category }}</small>
                </td>
                <td>{{ question.avgRank > 0 ? question.avgRank : '—' }}</td>
                <td>{{ question.pendingCollection ? '—' : `${question.mentionRate}%` }}</td>
                <td>{{ question.pendingCollection ? '—' : `${question.top3Rate}%` }}</td>
                <td>
                  <span class="status-pill" :class="statusOf(question).cls">{{ statusOf(question).text }}</span>
                  <small v-if="!question.pendingCollection" class="table-sub">
                    {{ question.realSample ? `${question.realSample} 真实` : '' }}
                    {{ question.realSample && question.seedSample ? ' / ' : '' }}
                    {{ question.seedSample ? `${question.seedSample} 演示` : '' }}
                  </small>
                </td>
                <td>
                  <button class="table-action" type="button" @click="openResponses(question.id)">原始回答</button>
                  <button v-if="canOperate()" class="table-action" type="button"
                          :disabled="busyId === question.id" @click="collect(question.id)">采集</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="empty-state">当前品牌暂无监控问题。</div>
      </div>
    </article>
  </template>

  <template v-else-if="state.monitorTab === '口碑监测'">
    <div class="grid grid-2">
      <article class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">AI 口碑情感分布</h3>
            <p class="card-subtitle">{{ state.demo ? '基于内置样例的语义判定' : '基于真实回答的语义判定' }}</p>
          </div>
          <span class="status-pill" :class="health >= 70 ? 'success' : 'warning'">{{ health >= 70 ? '健康' : '需关注' }}</span>
        </div>
        <div class="card-body">
          <div v-if="sentiment" class="sentiment-layout">
            <div class="donut" :style="{ background: `conic-gradient(#188038 0 ${sentiment.positive}%, #d9dce5 ${sentiment.positive}% ${sentiment.positive + sentiment.neutral}%, #d93025 ${sentiment.positive + sentiment.neutral}% 100%)` }">
              <div class="donut-center"><strong>{{ sentiment.score }}</strong><small>口碑健康度</small></div>
            </div>
            <div class="donut-legend">
              <div class="donut-legend-row"><span><i style="background:#188038" />正面</span><strong>{{ sentiment.positive }}%</strong></div>
              <div class="donut-legend-row"><span><i style="background:#d9dce5" />中性</span><strong>{{ sentiment.neutral }}%</strong></div>
              <div class="donut-legend-row"><span><i style="background:#d93025" />负面</span><strong>{{ sentiment.negative }}%</strong></div>
            </div>
          </div>
          <p v-else class="table-sub">本轮采集没有返回情感判定，先完成采集再看分布。</p>
          <div v-if="sentiment && sentiment.negative" class="risk-card">
            <strong>存在负面提及，需要核对原始表述</strong>
            <p>负面占比 {{ sentiment.negative }}%，建议回到响应明细核对上下文与引用源，不要只按比例下结论。</p>
          </div>
        </div>
      </article>
      <article class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">健康度口径</h3>
            <p class="card-subtitle">分数由回答情感加权得出，可复算</p>
          </div>
        </div>
        <div class="card-body">
          <div class="check-list">
            <div class="check-row"><Icon name="check" /><span>正面提及计 1 分</span><small>权重最高</small></div>
            <div class="check-row"><Icon name="check" /><span>中性提及计 0.6 分</span><small>部分计入</small></div>
            <div class="check-row"><Icon name="check" /><span>负面提及计 0 分</span><small>需要核对</small></div>
            <div class="check-row"><Icon name="info" /><span>当前健康度</span><small>{{ health }} 分</small></div>
          </div>
          <p class="form-help">健康度是描述性指标，不等同于品牌口碑结论；样本量不足时不应外推。</p>
        </div>
      </article>
    </div>
  </template>

  <template v-else-if="state.monitorTab === '引用源分析'">
    <article class="card">
      <div class="card-body">
        <div class="toolbar">
          <span class="form-help">按域名归类的{{ state.demo ? '样例' : '真实' }}引用，共 {{ state.citations.total || 0 }} 条</span>
        </div>
        <div v-if="citationRows.length" class="table-wrap">
          <table>
            <thead><tr><th>渠道类型</th><th>引用次数</th><th>引用占比</th><th>说明</th></tr></thead>
            <tbody>
              <tr v-for="row in citationRows" :key="row.type">
                <td><strong>{{ row.type }}</strong></td>
                <td>{{ row.count }}</td>
                <td><span class="mini-progress"><i :style="{ width: row.share + '%' }" /></span>{{ row.share }}%</td>
                <td class="muted">来自回答中的链接与检索结果</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-else class="table-sub">本次采集没有解析到引用源。不联网检索的引擎不会返回来源链接。</p>
      </div>
    </article>
  </template>

  <template v-else-if="state.monitorTab === '竞品监测'">
    <article class="card">
      <div class="table-wrap">
        <table>
          <thead><tr><th>品牌排名</th><th>声量份额</th><th>被提及次数</th><th>采集状态</th></tr></thead>
          <tbody>
            <tr v-for="row in competitors" :key="row.rank">
              <td>
                <span class="rank-number top">{{ row.rank }}</span>
                <strong>{{ row.name }}</strong>
                <span v-if="row.self" class="recommend-tag">本品</span>
              </td>
              <td><strong>{{ row.visibility }}%</strong></td>
              <td>{{ row.mention }}</td>
              <td>{{ row.hasData ? '已出现' : '未出现' }}</td>
            </tr>
            <tr v-if="!competitors.length"><td colspan="4" class="table-sub">尚未采集数据</td></tr>
          </tbody>
        </table>
      </div>
    </article>
  </template>

  <template v-else>
    <div class="snapshot-grid">
      <article v-for="item in responses" :key="item.id" class="snapshot-card">
        <div class="snapshot-preview">
          <div class="fake-question">Q：{{ String(item.question || '').slice(0, 40) }}</div>
          <div class="fake-answer" />
          <span class="status-pill success" style="position:absolute;right:8px;bottom:8px"><Icon name="shield" :size="10" />已采集</span>
        </div>
        <div class="snapshot-info">
          <strong>{{ item.engine }} · {{ item.mentioned ? `#${item.rank}` : '未提及' }}</strong>
          <p>{{ displayTime(item.collectedAt) }}</p>
          <button class="button small" type="button" @click="openModal(ResponseDetailModal, { item })">
            <Icon name="play" />查看回答
          </button>
        </div>
      </article>
      <div v-if="!responses.length" class="card"><div class="card-body"><p class="table-sub">还没有采集记录。</p></div></div>
    </div>
  </template>

  <div v-if="state.demo" class="demo-note mt-16">
    <Icon name="info" />离线界面演示：问题指标与原始回答均为内置样例，不代表真实采集结果。
  </div>
</template>
