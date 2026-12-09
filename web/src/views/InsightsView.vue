<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { changeDate, refreshOverview, state } from '@/store'
import { openModal } from '@/ui'
import { computeStability, STABILITY_SERIES } from '@/lib/algorithms'
import { engineClass } from '@/lib/nav'
import PageHeading from '@/components/PageHeading.vue'
import Icon from '@/components/Icon.vue'
import StabilityModal from '@/components/modals/StabilityModal.vue'

const router = useRouter()

const overview = computed(() => state.overview)
const sample = computed(() => Number(overview.value?.sampleSize) || 0)
const hasData = computed(() => !!overview.value?.hasRealData)
const metricVal = key => Number((overview.value?.metrics || []).find(item => item.key === key)?.value) || 0
const metricDelta = key => Number((overview.value?.metrics || []).find(item => item.key === key)?.delta) || 0

const mention = computed(() => metricVal('mention'))
const top3 = computed(() => metricVal('top3'))
const visibility = computed(() => metricVal('visibility'))
const health = computed(() => metricVal('health'))

const questions = computed(() => state.questions || [])
const pending = computed(() => questions.value.filter(item => item.pendingCollection))
const measured = computed(() => questions.value.filter(item => !item.pendingCollection))
const engines = computed(() => overview.value?.engines || [])

const channels = computed(() => {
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

const findings = computed(() => {
  const list = []
  if (mention.value > top3.value) {
    list.push(['high', 'P0 · 优先处理', '被提及但未进首选推荐位',
      `提及率 ${mention.value}% 明显高于 TOP3 推荐率 ${top3.value}%，说明品牌出现在答案里，但通常不在推荐序列的前三位。`,
      '可核对被提及句子的上下文与引用源', 'monitoring'])
  }
  if (top3.value < 30) {
    list.push(['medium', 'P1 · 值得优化', 'TOP3 推荐率偏低',
      `TOP3 推荐率 ${top3.value}%，低于 30% 的经验阈值。可优先查看排名靠后的问题，核对回答中的推荐结构。`,
      '建议复查排名靠后的监控问题', 'monitoring'])
  }
  if (health.value < 70) {
    list.push(['medium', 'P1 · 值得优化', '口碑健康度偏低',
      `健康度 ${health.value} 分（正面计 1 分、中性计 0.6 分），负面或中性提及占比较高，建议回到引用源核对具体表述。`,
      '建议核对负面提及的来源页面', 'attribution'])
  }
  if (pending.value.length) {
    list.push(['low', 'P2 · 待补齐', `${pending.value.length} 条问题还没有采集样本`,
      `已有 ${measured.value.length} 条问题完成采集，还有 ${pending.value.length} 条处于「待采集」状态，指标无法完整覆盖问题集。`,
      '补齐后可获得更完整的问题集指标', 'monitoring'])
  }
  if (metricDelta('mention') < 0) {
    list.push(['high', 'P0 · 优先处理', '提及率环比下降',
      `与上一等长周期相比，提及率下降 ${Math.abs(metricDelta('mention'))} 个百分点。环比基于真实数据计算，可对照同期的引用源变化排查。`,
      '对照引用源渠道构成变化', 'attribution'])
  }
  if (!list.length) {
    list.push(['low', 'P2 · 保持观察', '各项指标处于健康区间',
      `样本 ${sample.value} 条：提及率 ${mention.value}%、TOP3 ${top3.value}%、可见性 ${visibility.value} 分、健康度 ${health.value} 分，未触发任何告警规则。`,
      '继续按周期采集以积累趋势', 'overview'])
  }
  return list
})

const observations = computed(() => {
  const list = []
  if (measured.value.length) {
    const coverage = Math.round(measured.value.length * 1000 / Math.max(1, questions.value.length)) / 10
    list.push(['medium', '样本覆盖', `${measured.value.length}/${questions.value.length} 条问题已有样本`,
      `覆盖率 ${coverage}%。${pending.value.length ? `还有 ${pending.value.length} 条问题待采集，补齐后问题集指标会更完整。` : '问题集已全部覆盖。'}`,
      '可在「中立监测」新增问题', 'monitoring'])
  }
  if (channels.value.length) {
    list.push(['low', '引用源分布', `最集中的渠道是${channels.value[0].type}`,
      `该类型占全部引用的 ${channels.value[0].share}%（${channels.value[0].count} 次）。若过度集中在单一渠道，可考虑扩充信源结构。`,
      '按类型查看引用明细', 'attribution'])
  }
  const points = overview.value?.trendPoints || []
  if (points.length >= 2) {
    const first = Number(points[0].mentionRate) || 0
    const last = Number(points[points.length - 1].mentionRate) || 0
    const diff = Math.round((last - first) * 10) / 10
    list.push(['low', '趋势方向', `提及率${diff >= 0 ? '上升' : '下降'} ${Math.abs(diff)} 个百分点`,
      `从 ${points[0].date} 的 ${first}% 到 ${points[points.length - 1].date} 的 ${last}%，共 ${points.length} 个采样日。单点波动不代表长期趋势，需持续采集。`,
      '查看趋势曲线', 'overview'])
  }
  return list
})

const cards = computed(() => findings.value.concat(observations.value).slice(0, 3))

const stability = computed(() => (state.demo ? computeStability(STABILITY_SERIES) : null))
</script>

<template>
  <PageHeading title="洞察分析" desc="把排名、口碑和信源变化转化为可执行的优化任务。">
    <select class="select date-button" aria-label="统计周期" :value="state.date" @change="changeDate($event.target.value)">
      <option>近 7 天</option><option>近 30 天</option><option>近 90 天</option>
    </select>
    <button class="button" type="button" @click="refreshOverview()"><Icon name="refresh" />刷新指标</button>
    <button class="button" type="button" @click="router.push({ name: 'agent' })"><Icon name="agent" />交给 Agent 分析</button>
  </PageHeading>

  <article v-if="!hasData" class="card">
    <div class="card-body" style="text-align:center;padding:56px 24px">
      <div style="margin-bottom:14px;color:var(--muted-foreground)"><Icon name="insight" :size="34" /></div>
      <h2 class="card-title" style="margin-bottom:10px">洞察需要真实样本作为依据</h2>
      <p class="table-sub" style="max-width:560px;margin:0 auto 20px">
        当前品牌有 {{ questions.length }} 条监控问题，其中 {{ pending.length }} 条待采集、{{ measured.length }} 条已有样本。
        没有采集到真实回答时，这里不会生成任何诊断结论 —— 无依据不下判断。
      </p>
      <button class="button primary" type="button" @click="router.push({ name: 'overview' })"><Icon name="play" />前往总览触发采集</button>
      <p class="form-help" style="margin-top:16px">采集需要先在「引擎接入配置」里填入至少一个引擎的 API Key。</p>
    </div>
  </article>

  <template v-else>
    <div class="opportunity-banner">
      <span class="opportunity-icon"><Icon name="sparkles" :size="23" /></span>
      <div class="opportunity-copy">
        <h3>本期结论：{{ findings[0][2] }}</h3>
        <p>{{ state.demo ? `基于 ${sample} 条内置样例、${questions.length} 条监控问题的规则判定` : `基于 ${sample} 条真实回答、${questions.length} 条监控问题的规则判定` }}。所有结论都标注了依据，不包含预测性涨幅。</p>
      </div>
      <button class="button" type="button" @click="router.push({ name: 'monitoring' })">查看监测明细 <Icon name="arrow" /></button>
    </div>

    <section class="grid grid-3">
      <article v-for="(card, index) in cards" :key="index" class="card priority-card" :class="card[0]">
        <div class="priority-head">
          <span>{{ card[1] }}</span>
          <Icon :name="index === 0 ? 'alert' : index === 1 ? 'target' : 'insight'" :size="17" />
        </div>
        <h3>{{ card[2] }}</h3>
        <p>{{ card[3] }}</p>
        <div class="impact-row">
          <div><span>依据</span><strong style="display:block;margin-top:4px">{{ card[4] }}</strong></div>
          <button class="button small" type="button" @click="router.push({ name: card[5] })">
            去查看<Icon name="chevron" />
          </button>
        </div>
      </article>
    </section>

    <article v-if="stability" class="card mt-16">
      <div class="card-header">
        <div>
          <h2 class="card-title"><Icon name="activity" :size="16" />信源结构稳定性</h2>
          <p class="card-subtitle">11-10 至 11-17 · {{ stability.dayTransitions }} 次日间跳变 · 集合距离与份额距离双指标</p>
        </div>
        <span class="status-pill" :class="stability.score >= 80 ? 'success' : stability.score >= 60 ? 'info' : 'warning'">
          {{ stability.score >= 80 ? '结构稳定' : stability.score >= 60 ? '轻度波动' : '波动明显' }}
        </span>
      </div>
      <div class="card-body">
        <div style="display:grid;grid-template-columns:132px minmax(0,1fr) minmax(0,1.15fr);gap:28px;align-items:center">
          <div style="text-align:center">
            <div style="font-size:42px;font-weight:500;line-height:1.05;letter-spacing:-1px">{{ stability.score }}</div>
            <div class="form-help" style="margin-top:6px">稳定性分数</div>
            <div class="form-help" style="font-size:11px">0 分剧烈震荡 · 100 分结构不变</div>
          </div>
          <div class="stack" style="display:flex;flex-direction:column;gap:14px">
            <div>
              <div class="budget-row-head"><span>集合波动（信源进出）</span><strong>{{ stability.setVolatility.toFixed(3) }}</strong></div>
              <span class="mini-progress"><i :style="{ width: Math.round(Math.min(stability.setVolatility * 4, 1) * 100) + '%', background: '#1a73e8' }" /></span>
            </div>
            <div>
              <div class="budget-row-head"><span>份额波动（权重偏移）</span><strong>{{ stability.weightedVolatility.toFixed(3) }}</strong></div>
              <span class="mini-progress"><i :style="{ width: Math.round(Math.min(stability.weightedVolatility * 4, 1) * 100) + '%', background: '#f9ab00' }" /></span>
            </div>
            <div class="form-help">集合波动看信源名单的进出，份额波动看各信源引用占比的偏移。两者弱相关，故分开呈现，避免用单一指标掩盖真实变化。</div>
          </div>
          <div class="risk-card" style="margin:0" :style="stability.anomaly ? '' : 'border-left-color:#188038'">
            <template v-if="stability.anomaly">
              <strong>检测到异常跳变：{{ stability.anomaly.from }} → {{ stability.anomaly.to }}</strong>
              <p>份额偏移 {{ stability.anomaly.weightedDist }}，为日均 {{ stability.weightedVolatility }} 的
                {{ (stability.anomaly.weightedDist / stability.weightedVolatility).toFixed(1) }} 倍，超出随机波动区间，判定为信源结构突变。</p>
              <button class="table-action" type="button" @click="openModal(StabilityModal, { stability })">查看逐日归因 →</button>
            </template>
            <template v-else>
              <strong>未发现异常跳变</strong>
              <p>各日信源份额变化均落在随机波动区间内。</p>
            </template>
          </div>
        </div>
      </div>
    </article>

    <div class="main-grid equal-grid mt-16">
      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">各引擎真实表现</h2>
            <p class="card-subtitle">分引擎聚合的可见性得分</p>
          </div>
          <button class="card-link" type="button" @click="router.push({ name: 'monitoring' })">监测明细<Icon name="chevron" /></button>
        </div>
        <div class="card-body">
          <div v-if="engines.length" class="engine-list">
            <div v-for="(engine, index) in engines" :key="engine.name" class="engine-row">
              <span class="engine-logo" :class="engineClass[engine.name] || 'deepseek'">
                {{ engine.name === 'DeepSeek' ? 'DS' : engine.name.slice(0, 1) }}
              </span>
              <div>
                <div class="engine-name"><span>{{ engine.name }}</span><small>{{ index === 0 ? '表现最佳' : '' }}</small></div>
                <div class="engine-bar"><i :style="{ width: Math.max(3, Math.min(100, Number(engine.score) || 0)) + '%', background: ['#1a73e8', '#188038', '#1a73e8', '#f9ab00', '#8b5cf6'][index % 5] }" /></div>
              </div>
              <strong class="engine-score">{{ Number(engine.score) || 0 }}</strong>
            </div>
          </div>
          <p v-else class="table-sub">尚无引擎采样。</p>
        </div>
      </article>

      <article class="card">
        <div class="card-header">
          <div>
            <h2 class="card-title">引用源渠道构成</h2>
            <p class="card-subtitle">从真实回答解析的链接按类型聚合</p>
          </div>
          <button class="card-link" type="button" @click="router.push({ name: 'attribution' })">归因明细<Icon name="chevron" /></button>
        </div>
        <div class="card-body">
          <div class="table-wrap">
            <table>
              <thead><tr><th>渠道类型</th><th>占比</th><th>引用次数</th></tr></thead>
              <tbody>
                <tr v-for="row in channels" :key="row.type">
                  <td><strong>{{ row.type }}</strong></td>
                  <td><span class="mini-progress"><i :style="{ width: row.share + '%' }" /></span>{{ row.share }}%</td>
                  <td>{{ row.count }}</td>
                </tr>
                <tr v-if="!channels.length"><td colspan="3" class="table-sub">尚未解析到引用源</td></tr>
              </tbody>
            </table>
          </div>
        </div>
      </article>
    </div>

    <article class="card mt-16">
      <div class="card-header">
        <div>
          <h2 class="card-title">监控问题集表现</h2>
          <p class="card-subtitle">共 {{ questions.length }} 条问题 · {{ measured.length }} 条已有样本 · {{ pending.length }} 条待采集</p>
        </div>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>监控问题</th><th>平均排名</th><th>提及率</th><th>TOP3 推荐率</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="question in questions" :key="question.id">
              <td><span class="table-title">{{ question.text }}</span><small class="table-sub">{{ question.category || '未分类' }}</small></td>
              <td><span v-if="question.pendingCollection" class="status-pill warning">待采集</span><strong v-else>{{ question.avgRank || '—' }}</strong></td>
              <td>{{ question.pendingCollection ? '—' : (question.mentionRate || 0) + '%' }}</td>
              <td>{{ question.pendingCollection ? '—' : (question.top3Rate || 0) + '%' }}</td>
              <td><button class="table-action" type="button" @click="router.push({ name: 'monitoring' })">查看</button></td>
            </tr>
            <tr v-if="!questions.length"><td colspan="5" class="table-sub">还没有配置监控问题</td></tr>
          </tbody>
        </table>
      </div>
    </article>

    <div class="demo-note mt-16"><Icon name="info" />{{ state.demo
      ? `离线界面演示：结论基于 ${sample} 条内置样例推导，只用于展示规则逻辑，不代表真实采集结果。`
      : `本页结论由规则引擎基于 ${sample} 条真实回答推导，每条均标注依据；不展示无来源的「预计涨幅」。` }}</div>
  </template>
</template>
