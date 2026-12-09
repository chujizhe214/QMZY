<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { changeDate, refreshSources, state } from '@/store'
import { displayTime } from '@/lib/format'
import { engineClass } from '@/lib/nav'
import PageHeading from '@/components/PageHeading.vue'
import MetricCard from '@/components/MetricCard.vue'
import Icon from '@/components/Icon.vue'

const router = useRouter()

const CHANNEL_TONE = {
  官方网媒: '#1a73e8', 行业媒体: '#188038', 综合门户: '#a142f4',
  问答社区: '#f9ab00', 垂直媒体: '#12b5cb', 自媒体: '#e37400', 其他: '#9aa0a6'
}

const overview = computed(() => state.overview)
const sample = computed(() => Number(overview.value?.sampleSize) || 0)
const hasData = computed(() => !!overview.value?.hasRealData)
const metricVal = key => Number((overview.value?.metrics || []).find(item => item.key === key)?.value) || 0

const totalCitations = computed(() => Number(state.citations?.total) || 0)
const responseItems = computed(() => state.responses.items || [])

const channelRows = computed(() => {
  const byType = new Map()
  let total = 0
  ;(state.citations.domains || []).forEach(item => {
    const type = item.channelType || '其他'
    const count = Number(item.count) || 0
    byType.set(type, (byType.get(type) || 0) + count)
    total += count
  })
  return Array.from(byType, ([type, count]) => ({
    type, count, share: total ? Math.round(count * 1000 / total) / 10 : 0
  })).sort((a, b) => b.count - a.count)
})

const donutSegments = computed(() => {
  let acc = 0
  return channelRows.value.map(row => {
    const from = acc
    acc = Math.min(100, acc + row.share)
    return `${CHANNEL_TONE[row.type] || '#9aa0a6'} ${from}% ${acc}%`
  }).join(',')
})

const engineRows = computed(() => {
  const byEngine = new Map()
  responseItems.value.forEach(item => {
    const refs = (item.citations || []).length
    if (!refs) return
    const engine = item.engine || '未知'
    const current = byEngine.get(engine) || { engine, citations: 0, responses: 0 }
    current.citations += refs
    current.responses += 1
    byEngine.set(engine, current)
  })
  return Array.from(byEngine.values()).sort((a, b) => b.citations - a.citations)
})

const verdict = computed(() => {
  const mention = metricVal('mention')
  const top3 = metricVal('top3')
  return mention > top3
    ? `提及率 ${mention}% 高于 TOP3 推荐率 ${top3}%，说明品牌常被提到但没进入首选位，属于「有曝光、缺推荐」的状态。`
    : `提及率 ${mention}%，TOP3 推荐率 ${top3}%，整体处于健康区间。`
})
</script>

<template>
  <PageHeading title="效果归因" desc="让每一次内容投放都可追踪、可量化、可复盘，区分真实生效与模型随机波动。">
    <select class="select date-button" aria-label="统计周期" :value="state.date" @change="changeDate($event.target.value)">
      <option>近 7 天</option><option>近 30 天</option><option>近 90 天</option>
    </select>
    <button class="button" type="button" @click="refreshSources()"><Icon name="refresh" />刷新数据</button>
  </PageHeading>

  <article v-if="!hasData" class="card">
    <div class="card-body" style="text-align:center;padding:56px 24px">
      <div style="margin-bottom:14px;color:var(--muted-foreground)"><Icon name="activity" :size="34" /></div>
      <h2 class="card-title" style="margin-bottom:10px">还没有可归因的采集数据</h2>
      <p class="table-sub" style="max-width:520px;margin:0 auto 20px">
        效果归因依赖真实采集的 AI 回答与引用源。当前品牌尚未采集到任何样本，
        因此这里不会显示任何数字 —— 没有数据就不做推测。
      </p>
      <button class="button primary" type="button" @click="router.push({ name: 'overview' })"><Icon name="play" />前往总览触发采集</button>
      <p class="form-help" style="margin-top:16px">采集需要先在「引擎接入配置」里填入至少一个引擎的 API Key。</p>
    </div>
  </article>

  <template v-else>
    <section class="grid grid-4">
      <MetricCard label="本期答案样本" :value="String(sample)" unit="条" icon-name="database" tone="purple" />
      <MetricCard label="提及率" :value="String(metricVal('mention'))" unit="%" icon-name="radar" tone="teal" />
      <MetricCard label="TOP3 推荐率" :value="String(metricVal('top3'))" unit="%" icon-name="trophy" tone="orange" />
      <MetricCard label="累计引用次数" :value="String(totalCitations)" unit="次" icon-name="link" tone="blue" />
    </section>

    <div class="main-grid equal-grid">
      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title"><Icon name="link" :size="16" />引用源渠道构成</h2>
            <p class="card-subtitle">从真实回答中解析出的链接，按域名归类</p>
          </div>
        </div>
        <div class="card-body">
          <div v-if="channelRows.length" class="donut-layout">
            <div class="donut" :style="{ background: `conic-gradient(${donutSegments})` }">
              <div class="donut-center"><strong>{{ totalCitations }}</strong><small>总引用次数</small></div>
            </div>
            <div class="donut-legend">
              <div v-for="row in channelRows" :key="row.type" class="donut-legend-row">
                <span><i :style="{ background: CHANNEL_TONE[row.type] || '#9aa0a6' }" />{{ row.type }}</span>
                <strong>{{ row.count }} 次 · {{ row.share }}%</strong>
              </div>
            </div>
          </div>
          <p v-else class="table-sub">
            本次采集没有解析到引用源。DeepSeek 等不联网检索的引擎不会返回来源链接；
            换用开启联网检索的引擎可得到引用数据。
          </p>
        </div>
      </article>

      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title"><Icon name="gauge" :size="16" />本期归因结论</h2>
            <p class="card-subtitle">{{ state.demo ? `基于 ${sample} 条内置样例的规则判定` : `基于 ${sample} 条真实回答的规则判定` }}</p>
          </div>
          <span class="status-pill purple">规则引擎</span>
        </div>
        <div class="card-body">
          <div class="attribution-summary">
            <span class="roi-badge"><Icon name="trend" :size="14" />当前可见性 {{ metricVal('visibility') }} 分</span>
            <div class="big-number" style="margin-top:12px">{{ metricVal('mention') }}%</div>
            <p>{{ verdict }}</p>
            <p class="form-help" style="margin-top:10px">
              说明：本页不计算「净提升」或 ROI —— 那需要上一周期数据和投放成本，当前没有可靠来源，故不展示。
            </p>
            <button class="button small soft" type="button" @click="router.push({ name: 'insights' })">
              查看可执行洞察<Icon name="arrow" />
            </button>
          </div>
        </div>
      </article>
    </div>

    <article class="card mt-16">
      <div class="card-header">
        <div>
          <h2 class="card-title"><Icon name="activity" :size="16" />分引擎引用回流</h2>
          <p class="card-subtitle">基于最近 {{ responseItems.length }} 条回答统计，反映哪个引擎更愿意带出来源</p>
        </div>
      </div>
      <div class="card-body">
        <div v-if="engineRows.length" class="table-wrap">
          <table>
            <thead><tr><th>AI 引擎</th><th>样本内回答数</th><th>样本内引用数</th><th>平均每篇引用</th></tr></thead>
            <tbody>
              <tr v-for="row in engineRows" :key="row.engine">
                <td>
                  <div class="channel-name">
                    <span class="engine-logo" :class="engineClass[row.engine] || 'deepseek'">
                      {{ row.engine === 'DeepSeek' ? 'DS' : row.engine.slice(0, 1) }}
                    </span>
                    <strong>{{ row.engine }}</strong>
                  </div>
                </td>
                <td>{{ row.responses }}</td>
                <td><strong>{{ row.citations }}</strong></td>
                <td>{{ (row.citations / row.responses).toFixed(1) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-else class="table-sub">暂无引擎返回引用源。</p>
      </div>
    </article>

    <article class="card mt-16">
      <div class="card-header">
        <div>
          <h2 class="card-title">逐条回答归因</h2>
          <p class="card-subtitle">每条真实回答的提及状态、情感与引用数量，可回溯到原始记录</p>
        </div>
        <span class="status-pill success">{{ responseItems.length }} 条记录</span>
      </div>
      <div v-if="responseItems.length" class="table-wrap">
        <table>
          <thead><tr><th>监控问题 / 引擎</th><th>提及位次</th><th>情感</th><th>引用数</th><th>采集时间</th></tr></thead>
          <tbody>
            <tr v-for="item in responseItems.slice(0, 12)" :key="item.id">
              <td>
                <span class="table-title">{{ String(item.question || '').slice(0, 26) }}</span>
                <small class="table-sub">{{ item.engine || '—' }} · {{ item.model || '' }}</small>
              </td>
              <td><span class="status-pill" :class="item.mentioned ? 'success' : 'neutral'">{{ item.mentioned ? `提及 #${item.rank || '?'}` : '未提及' }}</span></td>
              <td>
                <span class="status-pill" :class="item.sentiment === 'positive' ? 'success' : item.sentiment === 'negative' ? 'danger' : 'neutral'">
                  {{ item.sentiment === 'positive' ? '正面' : item.sentiment === 'negative' ? '负面' : '中性' }}
                </span>
              </td>
              <td><strong>{{ (item.citations || []).length }}</strong></td>
              <td class="muted">{{ item.collectedAt ? displayTime(item.collectedAt) : '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-else class="card-body"><p class="table-sub">暂无回答记录。</p></div>
    </article>

    <div class="demo-note mt-16">
      <Icon name="info" />{{ state.demo
        ? `离线界面演示：本页数字来自内置样例（${sample} 条回答、${totalCitations} 条引用），不代表真实采集记录。`
        : `本页全部数字由 /api/citations 与 /api/responses 的真实记录聚合，共 ${sample} 条回答样本、${totalCitations} 条引用。` }}
    </div>
  </template>
</template>
