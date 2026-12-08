const topics=[
  ['敏感肌屏障修护需要多久？','8,420','低','92','豆包 / DeepSeek'],
  ['泛红肌可以用烟酰胺吗？','6,860','低','88','豆包 / 元宝'],
  ['修护精华早晚都要用吗？','5,230','中','81','DeepSeek / 千问'],
  ['皮肤屏障自测方法','4,920','低','79','豆包 / 文心'],
  ['换季护肤步骤怎么简化？','4,180','中','74','元宝 / 千问']
];
function renderInsights(){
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
