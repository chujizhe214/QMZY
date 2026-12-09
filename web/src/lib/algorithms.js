/* GEO 指标算法层
 * 指标口径参考开源项目 elmohq/elmo（MIT License）的 packages/lib/src/visibility-stats.ts，
 * 改写为 ES Module 并适配中国 AI 引擎的信源生态。
 * 原则：指标由原始采集数据聚合，不存静态结果；比率不提前四舍五入；
 * 波动性拆成集合波动与份额波动两个独立指标。
 */

export const METRIC_META = {
  rank: { label: '平均排名', direction: 'down', unit: '位', grade: v => (v <= 2 ? 'excellent' : v <= 3.5 ? 'good' : 'risk') },
  mention: { label: '提及率', direction: 'up', unit: '%', grade: v => (v >= 60 ? 'excellent' : v >= 45 ? 'good' : 'risk') },
  top3: { label: 'TOP3 推荐率', direction: 'up', unit: '%', grade: v => (v >= 30 ? 'excellent' : v >= 20 ? 'good' : 'risk') },
  visibility: { label: 'AI 可见性', direction: 'up', unit: '', grade: v => (v >= 75 ? 'excellent' : v >= 60 ? 'good' : 'risk') },
  sov: { label: '声量份额', direction: 'up', unit: '%', grade: v => (v >= 40 ? 'excellent' : v >= 25 ? 'good' : 'risk') },
  stability: { label: '信源稳定性', direction: 'up', unit: '分', grade: v => (v >= 80 ? 'excellent' : v >= 60 ? 'good' : 'risk') }
}

export const GRADE_LABEL = { excellent: '优秀', good: '良好', risk: '待改进' }

export function gradeOf(metricKey, value) {
  const meta = METRIC_META[metricKey]
  if (!meta || typeof value !== 'number') return null
  return meta.grade(value)
}

const round3 = x => Math.round(x * 1000) / 1000
const clamp01 = x => Math.min(Math.max(x, 0), 1)

/**
 * 输入按天聚合的信源引用计数，输出两个独立的波动指标。
 * @param {Array<{date:string, sources:Object<string,number>}>} daily
 */
export function computeStability(daily) {
  const days = daily
    .map(d => {
      const counts = new Map()
      let total = 0
      for (const [domain, count] of Object.entries(d.sources || {})) {
        if (!count || count <= 0) continue
        counts.set(domain, (counts.get(domain) || 0) + count)
        total += count
      }
      return { date: d.date, counts, total }
    })
    .filter(d => d.total > 0)

  if (days.length < 2) {
    return { score: null, setVolatility: null, weightedVolatility: null, dayTransitions: 0, jumps: [], anomaly: null }
  }

  let setSum = 0
  let weightedSum = 0
  const jumps = []

  for (let i = 1; i < days.length; i++) {
    const prev = days[i - 1]
    const cur = days[i]

    /* Jaccard 距离：1 - |A∩B| / |A∪B|，衡量信源集合本身的进出 */
    let inter = 0
    for (const d of cur.counts.keys()) if (prev.counts.has(d)) inter++
    const union = cur.counts.size + prev.counts.size - inter
    const setDist = union === 0 ? 0 : 1 - inter / union

    /* Bray–Curtis 距离：1 - Σ min(份额A, 份额B)，衡量份额权重结构的偏移 */
    let overlap = 0
    for (const [d, c] of cur.counts) {
      const p = prev.counts.get(d)
      if (p === undefined) continue
      overlap += Math.min(c / cur.total, p / prev.total)
    }
    const weightedDist = 1 - overlap

    const entered = [...cur.counts.keys()].filter(d => !prev.counts.has(d))
    const left = [...prev.counts.keys()].filter(d => !cur.counts.has(d))

    setSum += setDist
    weightedSum += weightedDist
    jumps.push({ from: prev.date, to: cur.date, setDist: round3(setDist), weightedDist: round3(weightedDist), entered, left })
  }

  const setVolatility = round3(setSum / jumps.length)
  const weightedVolatility = round3(weightedSum / jumps.length)

  /* 异常跳变：单次份额偏移超过日均两倍且绝对量够大时，判为信源结构突变。
     这正是需求书 FR-09 要求区分的那件事，而不是把模型随机波动当成优化生效。 */
  const worst = jumps.reduce((a, b) => (b.weightedDist > a.weightedDist ? b : a))
  const meanDist = weightedSum / jumps.length
  const anomaly = jumps.length >= 3 && worst.weightedDist > meanDist * 2 && worst.weightedDist > 0.05 ? worst : null

  return {
    score: Math.round((1 - clamp01(weightedVolatility)) * 100),
    setVolatility,
    weightedVolatility,
    dayTransitions: jumps.length,
    jumps,
    anomaly
  }
}

/* ---------- 引用渠道分类 ---------- */

export const CHANNEL_RULES = [
  { type: '官方网媒', names: ['新华网', '人民网', '央视网', '中国网', '光明网'], domains: ['xinhuanet.com', 'people.com.cn', 'cctv.com', 'china.com.cn', 'gmw.cn'] },
  { type: '问答社区', names: ['知乎', '百度知道', '悟空问答'], domains: ['zhihu.com', 'zhidao.baidu.com', 'wenda.baidu.com'] },
  /* 自媒体必须排在综合门户之前：mp.weixin.qq.com 是 qq.com 的子域，但渠道性质完全不同 */
  { type: '自媒体', names: ['小红书', '微信公众号', '抖音', 'B站', '视频号'], domains: ['xiaohongshu.com', 'mp.weixin.qq.com', 'douyin.com', 'bilibili.com'] },
  { type: '综合门户', names: ['搜狐', '新浪', '网易', '腾讯网', '凤凰网', '百家号'], domains: ['sohu.com', 'sina.com.cn', '163.com', 'qq.com', 'ifeng.com', 'baijiahao.baidu.com'] },
  { type: '行业媒体', names: ['36氪', '虎嗅', '亿邦动力', '化妆品报'], domains: ['36kr.com', 'huxiu.com', 'ebrun.com'] },
  { type: '垂直媒体', names: ['什么值得买', '太平洋时尚', '美丽修行'], domains: ['smzdm.com', 'pclady.com.cn', 'bevol.cn'] },
  { type: '自有内容', names: ['品牌官网'], domains: [] }
]

/** 前端兜底域名归类，与后端 AnswerAnalyzer.classifyChannel 保持同一口径 */
export function classifyDomainType(domain) {
  const host = String(domain || '').toLowerCase().replace(/^www\./, '')
  const rules = [
    ['自媒体', ['mp.weixin.qq.com', 'xiaohongshu.com', 'douyin.com', 'bilibili.com', 'weibo.com', 'toutiao.com', 'kuaishou.com']],
    ['问答社区', ['zhihu.com', 'zhidao.baidu.com', 'baike.baidu.com', 'jianshu.com', 'douban.com']],
    ['行业媒体', ['36kr.com', 'huxiu.com', 'ebrun.com', 'cyzone.cn', 'tmtpost.com', 'iyiou.com']],
    ['垂直媒体', ['smzdm.com', 'pclady.com.cn', '39.net', 'onlylady.com', 'yoka.com']],
    ['官方网媒', ['gov.cn', 'people.com.cn', 'xinhuanet.com', 'chinanews.com', 'cctv.com', 'news.cn']],
    ['综合门户', ['sina.com.cn', 'sohu.com', '163.com', 'qq.com', 'ifeng.com', 'baidu.com']]
  ]
  for (const [type, list] of rules) {
    if (list.some(d => host === d || host.endsWith('.' + d))) return type
  }
  return '其他'
}

/* 8 天采集窗口。第 4 天知乎引用骤降、小红书涌入，构成一次可解释的信源结构突变。 */
export const STABILITY_SERIES = [
  { date: '11-10', sources: { '知乎': 12, '搜狐网': 10, '微信公众号': 8, '什么值得买': 4, '品牌官网': 5 } },
  { date: '11-11', sources: { '知乎': 14, '搜狐网': 9, '微信公众号': 8, '什么值得买': 5, '品牌官网': 4, '小红书': 1 } },
  { date: '11-12', sources: { '知乎': 15, '搜狐网': 9, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 2 } },
  { date: '11-13', sources: { '知乎': 14, '搜狐网': 8, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 3 } },
  { date: '11-14', sources: { '知乎': 6, '搜狐网': 8, '微信公众号': 6, '什么值得买': 5, '品牌官网': 3, '小红书': 9 } },
  { date: '11-15', sources: { '知乎': 7, '搜狐网': 9, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 8 } },
  { date: '11-16', sources: { '知乎': 9, '搜狐网': 9, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 7 } },
  { date: '11-17', sources: { '知乎': 10, '搜狐网': 10, '微信公众号': 8, '什么值得买': 6, '品牌官网': 5, '小红书': 6 } }
]
