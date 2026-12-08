/* GEO 指标算法层
 * 指标口径参考开源项目 elmohq/elmo（MIT License）的 packages/lib/src/visibility-stats.ts，
 * 改写为原生 JS 并适配中国 AI 引擎的信源生态。
 *
 * 设计原则（与 elmo 一致）：
 * 1. 指标由原始采集数据聚合而来，不存储静态结果，因此可切换任意时间窗口。
 * 2. 比率全程不四舍五入，只在渲染时舍一次，避免表格求和与标题对不上。
 * 3. 波动性拆成两个独立指标：集合波动（谁进来了谁走了）与份额波动（权重变了多少）。
 */

/* ---------- 指标元数据：方向性与分级 ---------- */

const METRIC_META = {
  rank: { label: '平均排名', direction: 'down', unit: '位', grade: v => (v <= 2 ? 'excellent' : v <= 3.5 ? 'good' : 'risk') },
  mention: { label: '提及率', direction: 'up', unit: '%', grade: v => (v >= 60 ? 'excellent' : v >= 45 ? 'good' : 'risk') },
  top3: { label: 'TOP3 推荐率', direction: 'up', unit: '%', grade: v => (v >= 30 ? 'excellent' : v >= 20 ? 'good' : 'risk') },
  visibility: { label: 'AI 可见性', direction: 'up', unit: '', grade: v => (v >= 75 ? 'excellent' : v >= 60 ? 'good' : 'risk') },
  sov: { label: '声量份额', direction: 'up', unit: '%', grade: v => (v >= 40 ? 'excellent' : v >= 25 ? 'good' : 'risk') },
  stability: { label: '信源稳定性', direction: 'up', unit: '分', grade: v => (v >= 80 ? 'excellent' : v >= 60 ? 'good' : 'risk') }
};

const GRADE_LABEL = { excellent: '优秀', good: '良好', risk: '待改进' };

/* 排名类指标越低越好，其余越高越好。涨跌配色必须按方向判断，不能只看符号。 */
function metricIsImprovement(metricKey, delta) {
  const meta = METRIC_META[metricKey];
  if (!meta || typeof delta !== 'number' || Math.abs(delta) < 0.005) return null;
  return meta.direction === 'down' ? delta < 0 : delta > 0;
}

function gradeOf(metricKey, value) {
  const meta = METRIC_META[metricKey];
  if (!meta || typeof value !== 'number') return null;
  return meta.grade(value);
}

/* ---------- 声量份额 SOV ---------- */

/**
 * 份额 = 本品提及数 /（本品 + 全部竞品提及数）。
 * 返回不四舍五入的原始比率，交由视图层统一舍入一次。
 */
function computeShareOfVoice(brand, competitors) {
  let total = brand.mentions;
  for (const c of competitors) total += c.mentions;
  const mk = (name, mentions, isBrand) => ({
    name,
    mentions,
    isBrand,
    share: total === 0 ? 0 : mentions / total
  });
  const entries = [mk(brand.name, brand.mentions, true), ...competitors.map(c => mk(c.name, c.mentions, false))]
    .sort((a, b) => b.mentions - a.mentions);
  return { entries, brandShare: total === 0 ? null : brand.mentions / total, total };
}

/* ---------- 信源稳定性 ---------- */

const round3 = x => Math.round(x * 1000) / 1000;
const clamp01 = x => Math.min(Math.max(x, 0), 1);

/**
 * 输入按天聚合的信源引用计数，输出两个独立的波动指标。
 * @param {Array<{date:string, sources:Object<string,number>}>} daily
 */
function computeStability(daily) {
  const days = daily
    .map(d => {
      const counts = new Map();
      let total = 0;
      for (const [domain, count] of Object.entries(d.sources || {})) {
        if (!count || count <= 0) continue;
        counts.set(domain, (counts.get(domain) || 0) + count);
        total += count;
      }
      return { date: d.date, counts, total };
    })
    .filter(d => d.total > 0);

  if (days.length < 2) {
    return { score: null, setVolatility: null, weightedVolatility: null, dayTransitions: 0, jumps: [], anomaly: null };
  }

  let setSum = 0;
  let weightedSum = 0;
  const jumps = [];

  for (let i = 1; i < days.length; i++) {
    const prev = days[i - 1];
    const cur = days[i];

    /* Jaccard 距离：1 - |A∩B| / |A∪B|，衡量信源集合本身的进出 */
    let inter = 0;
    for (const d of cur.counts.keys()) if (prev.counts.has(d)) inter++;
    const union = cur.counts.size + prev.counts.size - inter;
    const setDist = union === 0 ? 0 : 1 - inter / union;

    /* Bray–Curtis 距离：1 - Σ min(份额A, 份额B)，衡量份额权重结构的偏移 */
    let overlap = 0;
    for (const [d, c] of cur.counts) {
      const p = prev.counts.get(d);
      if (p === undefined) continue;
      overlap += Math.min(c / cur.total, p / prev.total);
    }
    const weightedDist = 1 - overlap;

    const entered = [...cur.counts.keys()].filter(d => !prev.counts.has(d));
    const left = [...prev.counts.keys()].filter(d => !cur.counts.has(d));

    setSum += setDist;
    weightedSum += weightedDist;
    jumps.push({
      from: prev.date,
      to: cur.date,
      setDist: round3(setDist),
      weightedDist: round3(weightedDist),
      entered,
      left
    });
  }

  const setVolatility = round3(setSum / jumps.length);
  const weightedVolatility = round3(weightedSum / jumps.length);

  /* 异常跳变判定：单次份额偏移超过日均两倍且绝对量够大时，视为信源结构突变，
     而非大模型随机波动。这正是需求书 FR-09 要求区分的那件事。 */
  const worst = jumps.reduce((a, b) => (b.weightedDist > a.weightedDist ? b : a));
  const meanDist = weightedSum / jumps.length;
  const anomaly = jumps.length >= 3 && worst.weightedDist > meanDist * 2 && worst.weightedDist > 0.05 ? worst : null;

  return {
    score: Math.round((1 - clamp01(weightedVolatility)) * 100),
    setVolatility,
    weightedVolatility,
    dayTransitions: jumps.length,
    jumps,
    anomaly
  };
}

/** 找出波动最剧烈的一次日间跳变，用于归因展示。 */
function worstJump(stability) {
  if (!stability || !stability.jumps.length) return null;
  return stability.jumps.reduce((worst, j) => (j.weightedDist > worst.weightedDist ? j : worst));
}

/* ---------- 引用渠道分类 ---------- */

const CHANNEL_RULES = [
  { type: '官方网媒', names: ['新华网', '人民网', '央视网', '中国网', '光明网'], domains: ['xinhuanet.com', 'people.com.cn', 'cctv.com', 'china.com.cn', 'gmw.cn'] },
  { type: '问答社区', names: ['知乎', '百度知道', '悟空问答'], domains: ['zhihu.com', 'zhidao.baidu.com', 'wenda.baidu.com'] },
  /* 自媒体必须排在综合门户之前：mp.weixin.qq.com 是 qq.com 的子域，但渠道性质完全不同 */
  { type: '自媒体', names: ['小红书', '微信公众号', '抖音', 'B站', '视频号'], domains: ['xiaohongshu.com', 'mp.weixin.qq.com', 'douyin.com', 'bilibili.com'] },
  { type: '综合门户', names: ['搜狐', '新浪', '网易', '腾讯网', '凤凰网', '百家号'], domains: ['sohu.com', 'sina.com.cn', '163.com', 'qq.com', 'ifeng.com', 'baijiahao.baidu.com'] },
  { type: '行业媒体', names: ['36氪', '虎嗅', '亿邦动力', '化妆品报'], domains: ['36kr.com', 'huxiu.com', 'ebrun.com'] },
  { type: '垂直媒体', names: ['什么值得买', '太平洋时尚', '美丽修行'], domains: ['smzdm.com', 'pclady.com.cn', 'bevol.cn'] },
  { type: '自有内容', names: ['品牌官网'], domains: [] }
];

/**
 * 把信源名称或域名归到渠道类型。
 * 与 elmo 的判断一致：自有内容按域名归属，其余按"发布该回答的平台"归属。
 */
function classifyChannel(nameOrDomain = '') {
  const raw = String(nameOrDomain).toLowerCase().replace(/^https?:\/\//, '').replace(/\/.*$/, '');
  for (const rule of CHANNEL_RULES) {
    if (rule.names.some(n => nameOrDomain.includes(n))) return rule.type;
    if (rule.domains.some(d => raw === d || raw.endsWith('.' + d))) return rule.type;
  }
  return '其他信源';
}

/* ---------- 演示数据集 ---------- */

/* 8 天采集窗口。第 4 天知乎引用骤降、小红书涌入，构成一次可解释的信源结构突变。 */
const STABILITY_SERIES = [
  { date: '11-10', sources: { '知乎': 12, '搜狐网': 10, '微信公众号': 8, '什么值得买': 4, '品牌官网': 5 } },
  { date: '11-11', sources: { '知乎': 14, '搜狐网': 9, '微信公众号': 8, '什么值得买': 5, '品牌官网': 4, '小红书': 1 } },
  { date: '11-12', sources: { '知乎': 15, '搜狐网': 9, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 2 } },
  { date: '11-13', sources: { '知乎': 14, '搜狐网': 8, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 3 } },
  { date: '11-14', sources: { '知乎': 6, '搜狐网': 8, '微信公众号': 6, '什么值得买': 5, '品牌官网': 3, '小红书': 9 } },
  { date: '11-15', sources: { '知乎': 7, '搜狐网': 9, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 8 } },
  { date: '11-16', sources: { '知乎': 9, '搜狐网': 9, '微信公众号': 7, '什么值得买': 6, '品牌官网': 4, '小红书': 7 } },
  { date: '11-17', sources: { '知乎': 10, '搜狐网': 10, '微信公众号': 8, '什么值得买': 6, '品牌官网': 5, '小红书': 6 } }
];
