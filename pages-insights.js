/* 洞察分析 · 在线真实模式
 * 所有条目由 /api/overview 的真实指标、/api/questions 的真实问题状态推导，
 * 属于规则引擎判定（可解释、可复现），不是大模型臆测，也不会编造预期涨幅。
 * 无采集数据时明确提示去采集，不展示任何数字。
 */
function renderInsightsReal() {
  const o = state.overview;
  const sample = Number(o && o.sampleSize) || 0;
  const hasData = !!(o && o.hasRealData);
  const metricsArr = (o && o.metrics) || [];
  const metricVal = key => Number((metricsArr.find(m => m.key === key) || {}).value) || 0;
  const mut = key => Number((metricsArr.find(m => m.key === key) || {}).delta) || 0;

  const mention = metricVal('mention');
  const top3 = metricVal('top3');
  const visibility = metricVal('visibility');
  const health = metricVal('health');

  const questions = API.questions || [];
  const pending = questions.filter(q => q.pendingCollection);
  const measured = questions.filter(q => !q.pendingCollection);
  const engines = (o && o.engines) || [];
  const channels = citationChannelBreakdown();

  const actions = `${dateSelect()}<button class="button" data-action="refresh-overview">${icon('refresh')}刷新指标</button><button class="button" data-route="agent">${icon('agent')}交给 Agent 分析</button>`;

  if (!hasData) {
    return `${pageHeading('洞察分析','把排名、口碑和信源变化转化为可执行的优化任务。',actions)}
    <article class="card"><div class="card-body" style="text-align:center;padding:56px 24px">
      <div style="margin-bottom:14px;color:var(--muted-foreground)">${icon('insight',34)}</div>
      <h2 class="card-title" style="margin-bottom:10px">洞察需要真实样本作为依据</h2>
      <p class="table-sub" style="max-width:560px;margin:0 auto 20px">
        当前品牌有 ${questions.length} 条监控问题，其中 ${pending.length} 条待采集、${measured.length} 条已有样本。
        没有采集到真实回答时，这里不会生成任何诊断结论 —— 无依据不下判断。
      </p>
      <button class="button primary" data-route="overview">${icon('play')}前往总览触发采集</button>
      <p class="form-help" style="margin-top:16px">采集需要先在「引擎接入配置」里填入至少一个引擎的 API Key。</p>
    </div></article>`;
  }

  /* 诊断条目：每条都指明依据，并明确「不推测涨幅」 */
  const findings = [];
  if (mention > top3) {
    findings.push(['high', 'P0 · 优先处理', '被提及但未进首选推荐位',
      `提及率 ${mention}% 明显高于 TOP3 推荐率 ${top3}%，说明品牌出现在答案里，但通常不在推荐序列的前三位。`,
      '可核对被提及句子的上下文与引用源', 'insights']);
  }
  if (top3 < 30) {
    findings.push(['medium', 'P1 · 值得优化', 'TOP3 推荐率偏低',
      `TOP3 推荐率 ${top3}%，低于 30% 的经验阈值。可优先查看排名靠后的问题，核对回答中的推荐结构。`,
      '建议复查排名靠后的监控问题', 'monitoring']);
  }
  if (health < 70) {
    findings.push(['medium', 'P1 · 值得优化', '口碑健康度偏低',
      `健康度 ${health} 分（正面计 1 分、中性计 0.6 分），负面或中性提及占比较高，建议回到引用源核对具体表述。`,
      '建议核对负面提及的来源页面', 'attribution']);
  }
  if (pending.length) {
    findings.push(['low', 'P2 · 待补齐', `${pending.length} 条问题还没有采集样本`,
      `已有 ${measured.length} 条问题完成采集，还有 ${pending.length} 条处于「待采集」状态，指标无法完整覆盖问题集。`,
      '补齐后可获得更完整的问题集指标', 'monitoring']);
  }
  if (mut('mention') < 0) {
    findings.push(['high', 'P0 · 优先处理', '提及率环比下降',
      `与上一等长周期相比，提及率下降 ${Math.abs(mut('mention'))} 个百分点。环比基于真实数据计算，可对照同期的引用源变化排查。`,
      '对照引用源渠道构成变化', 'attribution']);
  }
  if (!findings.length) {
    findings.push(['low', 'P2 · 保持观察', '各项指标处于健康区间',
      `样本 ${sample} 条：提及率 ${mention}%、TOP3 ${top3}%、可见性 ${visibility} 分、健康度 ${health} 分，未触发任何告警规则。`,
      '继续按周期采集以积累趋势', 'overview']);
  }

  /* 观察项：用真实可算的数据把版面补满，全部来自样本本身，不做预测 */
  const observations = [];
  if (measured.length) {
    const coverage = Math.round(measured.length * 1000 / questions.length) / 10;
    observations.push(['medium', '样本覆盖', `${measured.length}/${questions.length} 条问题已有样本`,
      `覆盖率 ${coverage}%。${pending.length ? `还有 ${pending.length} 条问题待采集，补齐后问题集指标会更完整。` : '问题集已全部覆盖。'}`,
      '可在「中立监测」新增问题', 'monitoring']);
  }
  if (channels.length) {
    observations.push(['low', '引用源分布', `最集中的渠道是${channels[0].type}`,
      `该类型占全部引用的 ${channels[0].share}%（${channels[0].count} 次）。若过度集中在单一渠道，可考虑扩充信源结构。`,
      '按类型查看引用明细', 'attribution']);
  }
  const points = (o && o.trendPoints) || [];
  if (points.length >= 2) {
    const first = Number(points[0].mentionRate) || 0;
    const last = Number(points[points.length - 1].mentionRate) || 0;
    const diff = Math.round((last - first) * 10) / 10;
    observations.push(['low', '趋势方向', `提及率${diff >= 0 ? '上升' : '下降'} ${Math.abs(diff)} 个百分点`,
      `从 ${points[0].date} 的 ${first}% 到 ${points[points.length - 1].date} 的 ${last}%，共 ${points.length} 个采样日。单点波动不代表长期趋势，需持续采集。`,
      '查看趋势曲线', 'overview']);
  }

  const allCards = findings.concat(observations).slice(0, 3);

  const priorityCards = allCards.map((f, i) => `<article class="card priority-card ${f[0]}">
    <div class="priority-head"><span>${f[1]}</span>${icon(i === 0 ? 'alert' : i === 1 ? 'target' : 'insight', 17)}</div>
    <h3>${esc(f[2])}</h3><p>${esc(f[3])}</p>
    <div class="impact-row"><div><span>依据</span><strong style="display:block;margin-top:4px">${esc(f[4])}</strong></div>
    <button class="button small" data-route="${f[5]}">去查看${icon('chevron')}</button></div>
  </article>`).join('');

  const engineRows = engines.length
    ? engines.map((e, i) => `<div class="engine-row">${engineLogo(e.name)}
        <div><div class="engine-name"><span>${esc(e.name)}</span><small>${i === 0 ? '表现最佳' : ''}</small></div>
        <div class="engine-bar"><i style="width:${Math.max(3, Math.min(100, Number(e.score) || 0))}%;background:${engineColors[e.name] || '#1a73e8'}"></i></div></div>
        <strong class="engine-score">${Number(e.score) || 0}</strong></div>`).join('')
    : '<p class="table-sub">尚无引擎采样。</p>';

  const channelRows = channels.length
    ? channels.map(c => `<tr><td><strong>${esc(c.type)}</strong></td><td><span class="mini-progress"><i style="width:${c.share}%"></i></span>${c.share}%</td><td>${c.count}</td></tr>`).join('')
    : '<tr><td colspan="3" class="table-sub">尚未解析到引用源</td></tr>';

  const questionRows = questions.length
    ? questions.map((q, i) => `<tr data-search-row="${esc(q.text)}">
        <td><span class="table-title">${esc(q.text)}</span><small class="table-sub">${esc(q.category || '未分类')}</small></td>
        <td>${q.pendingCollection ? '<span class="status-pill warning">待采集</span>' : `<strong>${q.avgRank || '—'}</strong>`}</td>
        <td>${q.pendingCollection ? '—' : (q.mentionRate || 0) + '%'}</td>
        <td>${q.pendingCollection ? '—' : (q.top3Rate || 0) + '%'}</td>
        <td><button class="table-action" data-action="snapshot" data-index="${i}">查看</button></td>
      </tr>`).join('')
    : '<tr><td colspan="5" class="table-sub">还没有配置监控问题</td></tr>';

  const banner = `<div class="opportunity-banner"><span class="opportunity-icon">${icon('sparkles',23)}</span><div class="opportunity-copy">
    <h3>本期结论：${esc(findings[0][2])}</h3>
    <p>基于 ${sample} 条真实回答、${questions.length} 条监控问题的规则判定。所有结论都标注了依据，不包含预测性涨幅。</p></div>
    <button class="button" data-route="monitoring">查看监测明细 ${icon('arrow')}</button></div>`;

  return `${pageHeading('洞察分析','把排名、口碑和信源变化转化为可执行的优化任务。',actions)}
  ${banner}
  <section class="grid grid-3">${priorityCards}</section>
  <div class="main-grid equal-grid mt-16">
    <article class="card"><div class="card-header"><div><h2 class="card-title">各引擎真实表现</h2><p class="card-subtitle">分引擎聚合的可见性得分</p></div><button class="card-link" data-route="monitoring">监测明细${icon('chevron')}</button></div><div class="card-body"><div class="engine-list">${engineRows}</div></div></article>
    <article class="card"><div class="card-header"><div><h2 class="card-title">引用源渠道构成</h2><p class="card-subtitle">从真实回答解析的链接按类型聚合</p></div><button class="card-link" data-route="attribution">归因明细${icon('chevron')}</button></div><div class="card-body"><div class="table-wrap"><table><thead><tr><th>渠道类型</th><th>占比</th><th>引用次数</th></tr></thead><tbody>${channelRows}</tbody></table></div></div></article>
  </div>
  <article class="card mt-16"><div class="card-header"><div><h2 class="card-title">监控问题集表现</h2><p class="card-subtitle">共 ${questions.length} 条问题 · ${measured.length} 条已有样本 · ${pending.length} 条待采集</p></div></div><div class="table-wrap"><table><thead><tr><th>监控问题</th><th>平均排名</th><th>提及率</th><th>TOP3 推荐率</th><th>操作</th></tr></thead><tbody>${questionRows}</tbody></table></div></article>
  <div class="demo-note mt-16">${icon('info')}本页结论由规则引擎基于 ${sample} 条真实回答推导，每条均标注依据；不展示无来源的「预计涨幅」。</div>`;
}


const topics=[
  ['敏感肌屏障修护需要多久？','8,420','低','92','豆包 / DeepSeek'],
  ['泛红肌可以用烟酰胺吗？','6,860','低','88','豆包 / 元宝'],
  ['修护精华早晚都要用吗？','5,230','中','81','DeepSeek / 千问'],
  ['皮肤屏障自测方法','4,920','低','79','豆包 / 文心'],
  ['换季护肤步骤怎么简化？','4,180','中','74','元宝 / 千问']
];
function renderInsights(){
  if (API.online) return renderInsightsReal();
  return renderInsightsDemo();
}
function renderInsightsDemo(){
  const actions=`${dateSelect()}<button class="button" data-route="agent">${icon('agent')}交给 Agent 分析</button><button class="button primary" data-route="writing">${icon('edit')}生成优化稿件</button>`;
  const priorities=[
    ['high','P0 · 高优先级','竞品在 DeepSeek 形成信源压制','澜汐近 7 天新增 3 篇成分科普内容，导致本品在 5 个核心问题中的平均排名下降 1.8 位。','预计可见性 +6.2%','诊断详情'],
    ['medium','P1 · 中优先级','知乎专业信源覆盖不足','豆包在修护类问题中偏好引用知乎专业回答，本品相关覆盖仅为竞品的 42%。','预计提及率 +4.8%','补齐信源'],
    ['low','P2 · 增长机会','“屏障修护周期”话题缺口','该话题搜索需求增长 36%，现有答案内容同质化低，适合发布周期科普与实测内容。','预计新增曝光 +12%','创建稿件']
  ];
  const topicRows=topics.map((t,i)=>`<tr><td><span class="table-title">${t[0]}</span><small class="table-sub">近 30 天提问量持续增长</small></td><td>${t[1]}</td><td><span class="status-pill ${t[2]==='低'?'success':'warning'}">${t[2]}竞争</span></td><td><span class="topic-score">${icon('sparkles',12)}${t[3]}</span></td><td>${t[4]}</td><td><button class="button small ${state.addedTopics.has(i)?'soft':''}" data-action="add-topic" data-index="${i}" ${state.addedTopics.has(i)?'disabled':''}>${state.addedTopics.has(i)?icon('check')+'已加入':icon('plus')+'加入监控'}</button></td></tr>`).join('');
  return `${pageHeading('洞察分析','把排名、口碑和信源变化转化为可执行的优化任务。',actions)}
  <div class="opportunity-banner"><span class="opportunity-icon">${icon('sparkles',23)}</span><div class="opportunity-copy"><h3>本周最佳增长机会：补齐“屏障修护”内容矩阵</h3><p>综合 12,480 条答案与 186 个信源，Agent 建议优先完成 2 篇循证稿件，并分发至 4 个高采信渠道。</p></div><button class="button" data-route="agent">查看优化方案 ${icon('arrow')}</button></div>
  <section class="grid grid-3">${priorities.map((p,i)=>`<article class="card priority-card ${p[0]}"><div class="priority-head"><span>${p[1]}</span>${icon(i===0?'alert':i===1?'link':'insight',17)}</div><h3>${p[2]}</h3><p>${p[3]}</p><div class="impact-row"><div><span>预期影响</span><strong style="display:block;margin-top:4px">${p[4]}</strong></div><button class="button small" data-action="insight-action" data-index="${i}">${p[5]}${icon('chevron')}</button></div></article>`).join('')}</section>
  ${stabilityCard()}
  <div class="main-grid equal-grid mt-16"><article class="card"><div class="card-header"><div><h2 class="card-title">各引擎信源采信偏好</h2><p class="card-subtitle">识别高权重渠道，为发稿提供数据依据</p></div><button class="card-link" data-route="distribution">渠道库${icon('chevron')}</button></div><div class="card-body"><div class="table-wrap"><table><thead><tr><th>AI 引擎</th><th>首选信源</th><th>采信占比</th><th>高价值渠道</th></tr></thead><tbody><tr><td><div class="channel-name">${engineLogo('豆包')}<strong>豆包</strong></div></td><td>问答社区</td><td><span class="mini-progress"><i style="width:78%"></i></span>32.4%</td><td>知乎 · 搜狐</td></tr><tr><td><div class="channel-name">${engineLogo('DeepSeek')}<strong>DeepSeek</strong></div></td><td>权威媒体</td><td><span class="mini-progress"><i style="width:70%"></i></span>29.1%</td><td>新华网 · 人民网</td></tr><tr><td><div class="channel-name">${engineLogo('腾讯元宝')}<strong>腾讯元宝</strong></div></td><td>自媒体</td><td><span class="mini-progress"><i style="width:64%"></i></span>26.7%</td><td>微信公众号</td></tr><tr><td><div class="channel-name">${engineLogo('通义千问')}<strong>通义千问</strong></div></td><td>垂直媒体</td><td><span class="mini-progress"><i style="width:56%"></i></span>23.5%</td><td>什么值得买</td></tr></tbody></table></div></div></article><article class="card"><div class="card-header"><div><h2 class="card-title">竞品内容与信源差距</h2><p class="card-subtitle">本品 vs 澜汐 · 核心问题集</p></div><span class="status-pill warning">差距 6.2 分</span></div><div class="card-body"><div class="budget-list">${[['专业成分内容覆盖','本品 42% · 竞品 68%',42,68],['高权重媒体信源','本品 51% · 竞品 74%',51,74],['真实使用经验内容','本品 64% · 竞品 61%',64,61],['品牌官网结构化问答','本品 38% · 竞品 55%',38,55]].map(x=>`<div><div class="budget-row-head"><span>${x[0]}</span><strong>${x[1]}</strong></div><div class="progress-track" style="position:relative"><i style="width:${x[2]}%;background:#1a73e8"></i><i style="width:${x[3]}%;background:#dfe1e8;position:absolute;inset:0;z-index:-1"></i></div></div>`).join('')}</div><div class="risk-card" style="border-left-color:var(--orange);background:var(--orange-soft)"><strong>优先建议</strong><p>先补充成分机制与屏障周期内容，再布局权威媒体信源，可缩短与竞品的推荐位差距。</p></div></div></article></div>
  <article class="card mt-16"><div class="card-header"><div><h2 class="card-title">话题智能挖掘</h2><p class="card-subtitle">从真实提问与竞品覆盖中识别高需求、低竞争机会</p></div><button class="button small" data-action="refresh-topics">${icon('refresh')}换一批</button></div><div class="table-wrap"><table><thead><tr><th>潜力话题</th><th>月提问量</th><th>竞争程度</th><th>机会评分</th><th>主要引擎</th><th>操作</th></tr></thead><tbody>${topicRows}</tbody></table></div></article>`;
}

/* 信源结构稳定性诊断 —— 需求书 FR-09「区分优化真实生效与大模型随机波动」的可计算依据。
   分数由逐日信源份额的 Bray–Curtis 距离均值反推，异常跳变单独标记。 */
function stabilityCard() {
  const s = computeStability(STABILITY_SERIES);
  const a = s.anomaly;
  const grade = gradeOf('stability', s.score);
  const tone = grade === 'excellent' ? 'success' : grade === 'good' ? 'info' : 'warning';
  const label = grade === 'excellent' ? '结构稳定' : grade === 'good' ? '轻度波动' : '波动明显';
  const bar = (v, color) => `<span class="mini-progress"><i style="width:${Math.round(Math.min(v * 4, 1) * 100)}%;background:${color}"></i></span>`;
  const anomalyBlock = a
    ? `<div class="risk-card" style="margin:0">
        <strong>检测到异常跳变：${a.from} → ${a.to}</strong>
        <p>份额偏移 ${a.weightedDist}，为日均 ${s.weightedVolatility} 的 ${(a.weightedDist / s.weightedVolatility).toFixed(1)} 倍，超出随机波动区间，判定为信源结构突变。</p>
        <button class="table-action" data-action="stability-detail">查看逐日归因 →</button>
      </div>`
    : `<div class="risk-card" style="margin:0;border-left-color:#188038"><strong>未发现异常跳变</strong><p>各日信源份额变化均落在随机波动区间内。</p></div>`;
  return `<article class="card mt-16">
    <div class="card-header"><div><h2 class="card-title">${icon('activity',16)}信源结构稳定性</h2><p class="card-subtitle">11-10 至 11-17 · ${s.dayTransitions} 次日间跳变 · 集合距离与份额距离双指标</p></div><span class="status-pill ${tone}">${label}</span></div>
    <div class="card-body"><div style="display:grid;grid-template-columns:132px minmax(0,1fr) minmax(0,1.15fr);gap:28px;align-items:center">
      <div style="text-align:center">
        <div style="font-size:42px;font-weight:500;line-height:1.05;letter-spacing:-1px">${s.score}</div>
        <div class="form-help" style="margin-top:6px">稳定性分数</div>
        <div class="form-help" style="font-size:11px">0 分剧烈震荡 · 100 分结构不变</div>
      </div>
      <div class="stack" style="display:flex;flex-direction:column;gap:14px">
        <div><div class="budget-row-head"><span>集合波动（信源进出）</span><strong>${s.setVolatility.toFixed(3)}</strong></div>${bar(s.setVolatility, '#1a73e8')}</div>
        <div><div class="budget-row-head"><span>份额波动（权重偏移）</span><strong>${s.weightedVolatility.toFixed(3)}</strong></div>${bar(s.weightedVolatility, '#f9ab00')}</div>
        <div class="form-help">集合波动看信源名单的进出，份额波动看各信源引用占比的偏移。两者弱相关，故分开呈现，避免用单一指标掩盖真实变化。</div>
      </div>
      ${anomalyBlock}
    </div></div></article>`;
}

/* 逐日跳变明细，供弹窗展示 */
function stabilityDetailBody() {
  const s = computeStability(STABILITY_SERIES);
  const rows = s.jumps.map(j => `<tr><td>${j.from} → ${j.to}</td><td>${j.setDist.toFixed(3)}</td><td>${j.weightedDist.toFixed(3)}</td><td>${j.entered.length ? j.entered.join('、') : '—'}</td><td>${j.left.length ? j.left.join('、') : '—'}</td><td>${s.anomaly === j ? '<span class="status-pill danger">异常</span>' : '<span class="status-pill neutral">正常</span>'}</td></tr>`).join('');
  return `<div class="table-wrap"><table><thead><tr><th>日期区间</th><th>集合距离</th><th>份额距离</th><th>新增信源</th><th>流失信源</th><th>判定</th></tr></thead><tbody>${rows}</tbody></table></div>
  <p class="form-help" style="margin-top:12px">判定规则：单次份额距离超过日均两倍且大于 0.05 时标记为异常，说明信源结构发生突变而非日常波动。</p>`;
}
