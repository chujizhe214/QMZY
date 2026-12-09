<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { canOperate, changeDate, refreshOverview, routeAllowed, runCollect, state } from '@/store'
import { openModal } from '@/ui'
import { engineClass } from '@/lib/nav'
import PageHeading from '@/components/PageHeading.vue'
import MetricCard from '@/components/MetricCard.vue'
import LineChart from '@/components/LineChart.vue'
import Icon from '@/components/Icon.vue'
import EngineKeysModal from '@/components/modals/EngineKeysModal.vue'
import AddCompetitorModal from '@/components/modals/AddCompetitorModal.vue'

const router = useRouter()
const busy = ref(false)

const overview = computed(() => state.overview)
const metrics = computed(() => overview.value?.metrics || [])
const metricMap = computed(() => Object.fromEntries(metrics.value.map(item => [item.key, item])))
const sample = computed(() => Number(overview.value?.sampleSize) || 0)
const seedSample = computed(() => Number(overview.value?.seedSample) || 0)
const realSample = computed(() => Number(overview.value?.realSample) || 0)
const hasData = computed(() => !!overview.value?.hasRealData)
const points = computed(() => (overview.value?.trendPoints || []).map(point => Number(point.mentionRate)))
const spark = computed(() => (points.value.length >= 2 ? points.value : null))

const valueOf = key => {
  const item = metricMap.value[key]
  return (!item || !hasData.value) ? '—' : String(item.value)
}
const deltaOf = key => {
  const item = metricMap.value[key]
  if (!overview.value?.hasComparison || !item) return ''
  return `${item.delta > 0 ? '+' : ''}${item.delta}${item.unit === '%' ? '%' : ''}`
}

const trendLabels = computed(() => (overview.value?.trendPoints || []).map(point => String(point.date).slice(5)))

const palette = ['#1a73e8', '#188038', '#1a73e8', '#f9ab00', '#8b5cf6']

const engineRows = computed(() => (overview.value?.engines || []).map((engine, index) => ({
  ...engine,
  score: Number(engine.score) || 0,
  color: palette[index % palette.length]
})))

const competitorRows = computed(() => overview.value?.competitors || [])

const channels = computed(() => overview.value?.channels || [])
const totalRefs = computed(() => channels.value.reduce((sum, channel) => sum + (Number(channel.count) || 0), 0))
const donutSegments = computed(() => {
  let acc = 0
  return channels.value.map((channel, index) => {
    const from = acc
    acc = Math.min(100, acc + (Number(channel.share) || 0))
    return `${palette[index % palette.length]} ${from}% ${acc}%`
  }).join(',')
})

const insights = computed(() => {
  if (!hasData.value) {
    return [['info', 'var(--primary-soft)', 'var(--primary)', '尚无采集样本',
      '点击右上角「立即采集」，系统会真实调用已配置的引擎。采集完成后本页所有指标均由真实回答算出。', 'monitoring']]
  }
  const mention = Number(metricMap.value.mention?.value) || 0
  const top3 = Number(metricMap.value.top3?.value) || 0
  const health = Number(metricMap.value.health?.value) || 0
  const list = []
  if (mention > top3) list.push(['alert', 'var(--red-soft)', 'var(--red)', '被提及但未进首选位',
    `提及率 ${mention}% 高于 TOP3 推荐率 ${top3}%，说明品牌常被提到却没有进入首选推荐。`, 'insights'])
  if (top3 < 30) list.push(['target', 'var(--primary-soft)', 'var(--primary)', '推荐位次有提升空间',
    `TOP3 推荐率 ${top3}%，低于 30%。可优先优化高价值问题的答案结构。`, 'insights'])
  if (health < 70) list.push(['shield', 'var(--teal-soft)', 'var(--teal)', '口碑健康度偏低',
    `健康度 ${health} 分，负面或中性提及占比偏高，建议回到引用源核对。`, 'insights'])
  if (!list.length) list.push(['check', 'var(--teal-soft)', 'var(--teal)', '各项指标处于健康区间',
    `样本 ${sample.value} 条，提及率 ${mention}%，TOP3 ${top3}%，健康度 ${health} 分。`, 'insights'])
  return list
})

const loopSteps = [
  ['monitoring', '01', '中立监测', '排名 · 口碑 · 引用源'],
  ['insights', '02', '洞察分析', '诊断 · 话题 · 竞品'],
  ['writing', '03', '循证写作', '事实可核验的稿件'],
  ['distribution', '04', '精准发稿', '高采信渠道分发'],
  ['attribution', '05', '效果归因', '引用回流 · ROI 复盘']
].filter(step => routeAllowed(step[0]))

const note = computed(() => {
  if (state.demo) {
    return '离线界面演示：本页数字为内置样例，只用于展示界面与聚合逻辑，不代表任何真实采集结果。'
  }
  const source = seedSample.value
    ? `样本 ${sample.value} 条，其中真实调用 ${realSample.value} 条、演示样本 ${seedSample.value} 条（演示样本不调用引擎，只用于跑通聚合链路）`
    : `样本 ${sample.value} 条，全部来自真实调用`
  const comparison = overview.value?.hasComparison ? '环比为与上一等长周期的对比。' : '尚无上一周期数据，暂不显示环比。'
  return `本页指标由原始回答聚合得出：${source}。${comparison}`
})

const headingDesc = computed(() => `数据截至 ${new Date().toLocaleString('zh-CN')} · 样本 ${sample.value} 条`
  + (seedSample.value ? `（演示 ${seedSample.value}）` : ''))

async function collect() {
  if (busy.value) return
  busy.value = true
  try {
    const result = await runCollect()
    if (result === 'need-key') openModal(EngineKeysModal)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <PageHeading :title="`${state.brand?.name || ''}工作台`" :desc="headingDesc">
    <select class="select date-button" aria-label="统计周期" :value="state.date"
            @change="changeDate($event.target.value)">
      <option>近 7 天</option><option>近 30 天</option><option>近 90 天</option>
    </select>
    <button class="button" type="button" @click="refreshOverview()"><Icon name="refresh" />刷新指标</button>
    <button class="button primary" type="button" :disabled="busy" @click="collect"><Icon name="play" />立即采集</button>
  </PageHeading>

  <article v-if="!overview" class="card">
    <div class="card-body"><p class="table-sub">指标加载中，请稍候。</p></div>
  </article>

  <template v-else>
    <section class="grid grid-4">
      <MetricCard label="AI 可见性" :value="valueOf('visibility')" unit="分" :delta="deltaOf('visibility')"
                  icon-name="eye" tone="purple" :spark="spark" metric-key="visibility" />
      <MetricCard label="品牌提及率" :value="valueOf('mention')" unit="%" :delta="deltaOf('mention')"
                  icon-name="radar" tone="teal" :spark="spark" metric-key="mention" />
      <MetricCard label="TOP3 推荐率" :value="valueOf('top3')" unit="%" :delta="deltaOf('top3')"
                  icon-name="trophy" tone="orange" :spark="spark" metric-key="top3" />
      <MetricCard label="口碑健康度" :value="valueOf('health')" unit="分" :delta="deltaOf('health')"
                  icon-name="heart" tone="blue" :spark="spark" metric-key="health" />
    </section>

    <div class="main-grid">
      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title"><Icon name="activity" :size="16" />提及率趋势</h2>
            <p class="card-subtitle">按采集日聚合 · {{ points.length }} 个采样日</p>
          </div>
        </div>
        <div class="card-body" :class="{ 'chart-wrap': points.length >= 2 }">
          <LineChart v-if="points.length >= 2" :series="[{ color: '#1a73e8', data: points }]"
                     :labels="trendLabels" :max="100" />
          <p v-else class="table-sub">当前只有 {{ points.length }} 个采样日。连续两天以上采集后趋势图会自动展开，这里不做任何插值。</p>
        </div>
      </article>

      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title"><Icon name="globe" :size="16" />引擎可见性</h2>
            <p class="card-subtitle">{{ state.demo ? '离线样例数据，不代表真实采集' : '各平台真实回答的聚合表现' }}</p>
          </div>
        </div>
        <div class="card-body">
          <div v-if="engineRows.length" class="engine-list">
            <div v-for="(engine, index) in engineRows" :key="engine.name" class="engine-row">
              <span class="engine-logo" :class="engineClass[engine.name] || 'deepseek'">
                {{ engine.name === 'DeepSeek' ? 'DS' : engine.name.slice(0, 1) }}
              </span>
              <div>
                <div class="engine-name"><span>{{ engine.name }}</span><small>{{ index === 0 ? '表现最佳' : '' }}</small></div>
                <div class="engine-bar"><i :style="{ width: Math.max(3, Math.min(100, engine.score)) + '%', background: engine.color }" /></div>
              </div>
              <strong class="engine-score">{{ engine.score }}</strong>
            </div>
          </div>
          <p v-else class="table-sub">尚未采集任何引擎数据。</p>
        </div>
      </article>
    </div>

    <div class="mt-16">
      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">GEO 优化闭环</h2>
            <p class="card-subtitle">从数据发现问题，以效果验证每一次优化</p>
          </div>
          <span class="status-pill" :class="sample ? 'success' : ''"><i />{{ sample ? '运行正常' : '待采集' }}</span>
        </div>
        <div class="loop-strip">
          <button v-for="step in loopSteps" :key="step[0]" class="loop-step" type="button"
                  @click="router.push({ name: step[0] })">
            <span class="loop-number">{{ step[1] }}</span><strong>{{ step[2] }}</strong><small>{{ step[3] }}</small>
          </button>
        </div>
      </article>
    </div>

    <div class="main-grid equal-grid">
      <div class="stack">
        <article class="card">
          <div class="card-header">
            <div>
              <h2 class="card-title">数据洞察</h2>
              <p class="card-subtitle">{{ state.demo ? `基于 ${sample} 条内置样例自动判定` : `基于 ${sample} 条真实回答自动判定` }}</p>
            </div>
            <span class="status-pill purple">规则引擎</span>
          </div>
          <div class="card-body">
            <div class="insight-list">
              <div v-for="(item, index) in insights" :key="index" class="insight-item"
                   @click="router.push({ name: item[5] })">
                <span class="insight-mark" :style="{ background: item[1], color: item[2] }"><Icon :name="item[0]" /></span>
                <div class="insight-copy"><strong>{{ item[3] }}</strong><p>{{ item[4] }}</p></div>
                <Icon name="chevron" />
              </div>
            </div>
          </div>
        </article>

        <article class="card">
          <div class="card-header">
            <div>
              <h2 class="card-title"><Icon name="barChart" :size="16" />品牌竞争格局</h2>
              <p class="card-subtitle">同一批回答中各品牌的声量占比 · 只比对同行业已录入品牌</p>
            </div>
            <button v-if="canOperate()" class="button small" type="button"
                    @click="openModal(AddCompetitorModal)"><Icon name="plus" />添加竞品</button>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>排名 / 品牌</th><th>声量份额</th><th>被提及次数</th><th>采集状态</th></tr></thead>
              <tbody>
                <tr v-for="row in competitorRows" :key="row.rank">
                  <td>
                    <span class="rank-number" :class="{ top: row.rank <= 3 }">{{ row.rank }}</span>
                    <span class="table-title">{{ row.name }}</span>
                    <span v-if="row.self" class="recommend-tag">本品</span>
                  </td>
                  <td><strong>{{ row.visibility }}%</strong></td>
                  <td>{{ row.mention }}</td>
                  <td>{{ row.hasData ? '已出现' : '未出现' }}</td>
                </tr>
                <tr v-if="!competitorRows.length"><td colspan="4" class="table-sub">尚未采集数据</td></tr>
              </tbody>
            </table>
          </div>
        </article>
      </div>

      <div class="stack">
        <article class="card">
          <div class="card-header">
            <div>
              <h2 class="card-title"><Icon name="link" :size="16" />引用源构成</h2>
              <p class="card-subtitle">共追踪到 {{ totalRefs }} 次有效引用</p>
            </div>
          </div>
          <div class="card-body">
            <div v-if="channels.length" class="donut-layout">
              <div class="donut" :style="{ background: `conic-gradient(${donutSegments})` }">
                <div class="donut-center"><strong>{{ totalRefs }}</strong><small>总引用次数</small></div>
              </div>
              <div class="donut-legend">
                <div v-for="(channel, index) in channels" :key="channel.type" class="donut-legend-row">
                  <span><i :style="{ background: palette[index % palette.length] }" />{{ channel.type }}</span>
                  <strong>{{ channel.share }}%</strong>
                </div>
              </div>
            </div>
            <p v-else class="table-sub">尚未解析到引用源。回答中出现的链接与引擎检索结果会记录在这里。</p>
          </div>
        </article>

        <article class="card">
          <div class="card-header">
            <div>
              <h2 class="card-title"><Icon name="database" :size="16" />采集覆盖</h2>
              <p class="card-subtitle">{{ state.demo ? '离线样例量，不落库' : '真实调用与样本量' }}</p>
            </div>
            <span class="status-pill" :class="sample ? 'success' : ''"><i />{{ sample ? '运行中' : '待采集' }}</span>
          </div>
          <div class="card-body">
            <div class="grid grid-3">
              <div><strong style="font-size:20px">{{ overview.questionCount || 0 }}</strong><small class="table-sub">监控问题</small></div>
              <div><strong style="font-size:20px">{{ (overview.engines || []).length }}</strong><small class="table-sub">已采集引擎</small></div>
              <div><strong style="font-size:20px">{{ sample }}</strong><small class="table-sub">本期答案样本</small></div>
            </div>
          </div>
        </article>
      </div>
    </div>

    <div class="demo-note mt-16"><Icon name="info" />{{ note }}</div>
  </template>
</template>
