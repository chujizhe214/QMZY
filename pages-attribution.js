/* 效果归因
 * 在线模式：全部由 /api/citations（真实引用）与 /api/overview（真实指标）驱动。
 * 没有采集数据时如实显示空状态，不展示任何编造数字。
 * 离线演示模式（双击 index.html 或 ?demo=1）才回落到内置演示数据。
 */

const attributionDemoRows = [
  ['神经酰胺与屏障脂质：成分机制科普','什么值得买','11-08','580','86','DeepSeek · 豆包','+8.4%','显著生效'],
  ['学生党如何选择温和修护精华？','微信公众号精选','11-05','360','64','腾讯元宝','+5.2%','显著生效'],
  ['换季泛红的护肤步骤指南','搜狐网 · 知乎','10-29','1,140','92','豆包 · 文心','+6.7%','显著生效'],
  ['精华可以天天使用吗？','地方生活门户','10-25','220','18','文心一言','+0.8%','模型波动'],
  ['敏感肌修护的常见误区','品牌官网','10-21','0','126','DeepSeek · 千问','+9.6%','显著生效']
];

const CHANNEL_TONE = {
  '官方网媒': '#1a73e8', '行业媒体': '#188038', '综合门户': '#a142f4',
  '问答社区': '#f9ab00', '垂直媒体': '#12b5cb', '自媒体': '#e37400', '其他': '#9aa0a6'
};

/** 引用源构成：按渠道类型聚合真实引用，返回 [{type,count,share}] */
function citationChannelBreakdown() {
  const domains = (state.citations && state.citations.domains) || [];
  const byType = new Map();
  let total = 0;
  domains.forEach(d => {
    const type = d.channelType || classifyDomainType(d.domain);
    const count = Number(d.count) || 0;
    byType.set(type, (byType.get(type) || 0) + count);
    total += count;
  });
  return Array.from(byType, ([type, count]) => ({
    type, count, share: total ? Math.round(count * 1000 / total) / 10 : 0
  })).sort((a, b) => b.count - a.count);
}

/** 前端兜底域名归类，与后端 AnswerAnalyzer.classifyChannel 保持同一口径 */
function classifyDomainType(domain) {
  const host = String(domain || '').toLowerCase().replace(/^www\./, '');
  const rules = [
    ['自媒体', ['mp.weixin.qq.com', 'xiaohongshu.com', 'douyin.com', 'bilibili.com', 'weibo.com', 'toutiao.com', 'kuaishou.com']],
    ['问答社区', ['zhihu.com', 'zhidao.baidu.com', 'baike.baidu.com', 'jianshu.com', 'douban.com']],
    ['行业媒体', ['36kr.com', 'huxiu.com', 'ebrun.com', 'cyzone.cn', 'tmtpost.com', 'iyiou.com']],
    ['垂直媒体', ['smzdm.com', 'pclady.com.cn', '39.net', 'onlylady.com', 'yoka.com']],
    ['官方网媒', ['gov.cn', 'people.com.cn', 'xinhuanet.com', 'chinanews.com', 'cctv.com', 'news.cn']],
    ['综合门户', ['sina.com.cn', 'sohu.com', '163.com', 'qq.com', 'ifeng.com', 'baidu.com']]
  ];
  for (const [type, list] of rules) {
    if (list.some(d => host === d || host.endsWith('.' + d))) return type;
  }
  return '其他';
}

/** 按引擎聚合真实引用，用于「引用回流」的引擎维度 */
function citationEngineBreakdown() {
  const items = (state.responses && state.responses.items) || [];
  const byEngine = new Map();
  items.forEach(item => {
    const refs = (item.citations || []).length;
    if (!refs) return;
    const engine = item.engine || '未知';
    const cur = byEngine.get(engine) || { engine, citations: 0, responses: 0 };
    cur.citations += refs;
    cur.responses += 1;
    byEngine.set(engine, cur);
  });
  return Array.from(byEngine.values()).sort((a, b) => b.citations - a.citations);
}

function renderAttribution() {
  if (!API.online) return renderAttributionDemo();
  return renderAttributionReal();
}

/** 在线：真实数据 */
function renderAttributionReal() {
  const o = state.overview;
  const sample = Number(o && o.sampleSize) || 0;
  const hasData = !!(o && o.hasRealData);
  const channelRows = citationChannelBreakdown();
  const engineRows = citationEngineBreakdown();
  const totalCitations = Number((state.citations && state.citations.total) || 0);
  const responseItems = (state.responses && state.responses.items) || [];

  const actions = `${dateSelect()}<button class="button" data-action="refresh-sources">${icon('refresh')}刷新数据</button>`;

  if (!hasData) {
    return `${pageHeading('效果归因','让每一次内容投放都可追踪、可量化、可复盘，区分真实生效与模型随机波动。',actions)}
    <article class="card"><div class="card-body" style="text-align:center;padding:56px 24px">
      <div style="margin-bottom:14px;color:var(--muted-foreground)">${icon('activity',34)}</div>
      <h2 class="card-title" style="margin-bottom:10px">还没有可归因的采集数据</h2>
      <p class="table-sub" style="max-width:520px;margin:0 auto 20px">
        效果归因依赖真实采集的 AI 回答与引用源。当前品牌尚未采集到任何样本，
        因此这里不会显示任何数字 —— 没有数据就不做推测。
      </p>
      <button class="button primary" data-route="overview">${icon('play')}前往总览触发采集</button>
      <p class="form-help" style="margin-top:16px">采集需要先在「引擎接入配置」里填入至少一个引擎的 API Key。</p>
    </div></article>`;
  }

  const metricsArr = (o && o.metrics) || [];
  const metricVal = key => Number((metricsArr.find(m => m.key === key) || {}).value) || 0;
  const mention = metricVal('mention');
  const top3 = metricVal('top3');
  const visibility = metricVal('visibility');

  const metrics = `<section class="grid grid-4">
    ${metricCard('本期答案样本', String(sample), '条', '', 'database', 'purple', null)}
    ${metricCard('提及率', String(mention), '%', '', 'radar', 'teal', null)}
    ${metricCard('TOP3 推荐率', String(top3), '%', '', 'trophy', 'orange', null)}
    ${metricCard('累计引用次数', String(totalCitations), '次', '', 'link', 'blue', null)}
  </section>`;

  const typeRows = channelRows.map(r => `<div class="donut-legend-row"><span><i style="background:${CHANNEL_TONE[r.type] || '#9aa0a6'}"></i>${esc(r.type)}</span><strong>${r.count} 次 · ${r.share}%</strong></div>`).join('');
  let acc = 0;
  const segments = channelRows.map(r => {
    const from = acc;
    acc = Math.min(100, acc + r.share);
    return `${CHANNEL_TONE[r.type] || '#9aa0a6'} ${from}% ${acc}%`;
  }).join(',');
  const donut = channelRows.length
    ? `<div class="donut-layout"><div class="donut" style="background:conic-gradient(${segments})"><div class="donut-center"><strong>${totalCitations}</strong><small>总引用次数</small></div></div><div class="donut-legend">${typeRows}</div></div>`
    : `<p class="table-sub">本次采集没有解析到引用源。DeepSeek 等不联网检索的引擎不会返回来源链接；换用开启联网检索的引擎可得到引用数据。</p>`;

  const engineTable = engineRows.length
    ? `<div class="table-wrap"><table><thead><tr><th>AI 引擎</th><th>样本内回答数</th><th>样本内引用数</th><th>平均每篇引用</th></tr></thead><tbody>${engineRows.map(e => `<tr><td><div class="channel-name">${engineLogo(e.engine)}<strong>${esc(e.engine)}</strong></div></td><td>${e.responses}</td><td><strong>${e.citations}</strong></td><td>${(e.citations / e.responses).toFixed(1)}</td></tr>`).join('')}</tbody></table></div>`
    : `<p class="table-sub">暂无引擎返回引用源。</p>`;

  const verdict = mention > top3
    ? `提及率 ${mention}% 高于 TOP3 推荐率 ${top3}%，说明品牌常被提到但没进入首选位，属于「有曝光、缺推荐」的状态。`
    : `提及率 ${mention}%，TOP3 推荐率 ${top3}%，整体处于健康区间。`;

  const sampleRows = responseItems.slice(0, 12).map(item => {
    const refs = (item.citations || []).length;
    return `<tr>
      <td><span class="table-title">${esc(String(item.question || '').slice(0, 26))}</span><small class="table-sub">${esc(item.engine || '—')} · ${esc(item.model || '')}</small></td>
      <td><span class="status-pill ${item.mentioned ? 'success' : 'neutral'}">${item.mentioned ? '提及 #' + (item.rank || '?') : '未提及'}</span></td>
      <td><span class="status-pill ${item.sentiment === 'positive' ? 'success' : item.sentiment === 'negative' ? 'danger' : 'neutral'}">${item.sentiment === 'positive' ? '正面' : item.sentiment === 'negative' ? '负面' : '中性'}</span></td>
      <td><strong>${refs}</strong></td>
      <td class="muted">${item.collectedAt ? displayTime(item.collectedAt) : '—'}</td>
    </tr>`;
  }).join('');

  const sampleTable = `<article class="card mt-16"><div class="card-header"><div><h2 class="card-title">逐条回答归因</h2><p class="card-subtitle">每条真实回答的提及状态、情感与引用数量，可回溯到原始记录</p></div><span class="status-pill success">${responseItems.length} 条记录</span></div>${sampleRows ? `<div class="table-wrap"><table><thead><tr><th>监控问题 / 引擎</th><th>提及位次</th><th>情感</th><th>引用数</th><th>采集时间</th></tr></thead><tbody>${sampleRows}</tbody></table></div>` : '<div class="card-body"><p class="table-sub">暂无回答记录。</p></div>'}</article>`;

  return `${pageHeading('效果归因','让每一次内容投放都可追踪、可量化、可复盘，区分真实生效与模型随机波动。',actions)}
  ${metrics}
  <div class="main-grid equal-grid">
    <article class="card"><div class="card-header"><div><h2 class="card-title">${icon('link',16)}引用源渠道构成</h2><p class="card-subtitle">从真实回答中解析出的链接，按域名归类</p></div></div><div class="card-body">${donut}</div></article>
    <article class="card"><div class="card-header"><div><h2 class="card-title">${icon('gauge',16)}本期归因结论</h2><p class="card-subtitle">基于 ${sample} 条真实回答的规则判定</p></div><span class="status-pill purple">规则引擎</span></div><div class="card-body">
      <div class="attribution-summary">
        <span class="roi-badge">${icon('trend',14)}当前可见性 ${visibility} 分</span>
        <div class="big-number" style="margin-top:12px">${mention}%</div>
        <p>${esc(verdict)}</p>
        <p class="form-help" style="margin-top:10px">说明：本页不计算「净提升」或 ROI —— 那需要上一周期数据和投放成本，当前没有可靠来源，故不展示。</p>
        <button class="button small soft" data-route="insights">查看可执行洞察${icon('arrow')}</button>
      </div>
    </div></article>
  </div>
  <article class="card mt-16"><div class="card-header"><div><h2 class="card-title">${icon('activity',16)}分引擎引用回流</h2><p class="card-subtitle">基于最近 ${responseItems.length} 条回答统计，反映哪个引擎更愿意给出来源</p></div></div><div class="card-body">${engineTable}</div></article>
  ${sampleTable}
  <div class="demo-note mt-16">${icon('info')}本页全部数字由 /api/citations 与 /api/responses 的真实记录聚合，共 ${sample} 条回答样本、${totalCitations} 条引用。</div>`;
}

/** 离线演示：保留原有内置样例，明确标注 */
function renderAttributionDemo() {
  const actions=`${dateSelect()}<button class="button" data-action="export-report">${icon('download')}导出归因报告</button><button class="button primary" data-route="insights">${icon('insight')}生成复盘策略</button>`;
  const metrics=`<section class="grid grid-4">${metricCard('本期发布投入','12,800','元','+6.4%','wallet','purple',[8,9,9,10,11,11,12,13])}${metricCard('稿件引用回流','386','次','+28.6%','link','teal',[180,200,225,240,276,300,344,386])}${metricCard('单次引用成本','33.16','元','-18.2%','attribution','orange',[51,49,46,45,42,40,36,33])}${metricCard('可归因可见性提升','18.6','%','+7.3%','trend','blue',[6,7,8,10,11,13,15,19])}</section>`;
  return `${pageHeading('效果归因','让每一次内容投放都可追踪、可量化、可复盘，区分真实生效与模型随机波动。',actions)}${metrics}<div class="main-grid equal-grid"><article class="card"><div class="card-header"><div><h2 class="card-title">引用回流趋势</h2><p class="card-subtitle">发布后持续追踪各 AI 引擎的引用情况</p></div><div class="chart-legend"><span class="legend-item"><i style="background:#1a73e8"></i>引用次数</span><span class="legend-item"><i style="background:#188038"></i>收录篇数 × 5</span></div></div><div class="card-body">${lineChart([{color:'#1a73e8',data:[28,42,56,61,76,82,88,96]},{color:'#188038',data:[20,25,35,40,38,50,55,60]}])}</div></article><article class="card"><div class="card-header"><div><h2 class="card-title">本期归因结论</h2><p class="card-subtitle">对照组与模型随机波动已校正</p></div><span class="status-pill success">高置信度</span></div><div class="card-body attribution-hero"><div class="attribution-summary"><span class="roi-badge">${icon('trend',14)}优化真实生效</span><div class="big-number" style="margin-top:12px">+18.6%</div><p>剔除大模型随机波动后，本期内容与渠道优化为品牌带来的 AI 可见性净提升。</p><button class="button small soft" data-route="insights">查看下一步策略${icon('arrow')}</button></div><div class="attribution-flow"><div class="flow-node"><strong>24</strong><small>发布稿件</small></div><span class="flow-arrow">${icon('arrow')}</span><div class="flow-node"><strong>19</strong><small>AI 已收录</small></div><span class="flow-arrow">${icon('arrow')}</span><div class="flow-node"><strong>386</strong><small>引用回流</small></div></div></div></article></div><article class="card mt-16"><div class="card-header"><div><h2 class="card-title">逐篇闭环归因</h2><p class="card-subtitle">关联发布成本、引用引擎与监控问题，量化每篇内容的真实产出</p></div><div class="segmented"><button class="active">全部内容</button><button>文章</button><button>视频</button></div></div><div class="table-wrap"><table><thead><tr><th>稿件</th><th>发布渠道 / 日期</th><th>成本</th><th>引用次数</th><th>引用引擎</th><th>关联问题可见性</th><th>归因判断</th><th>操作</th></tr></thead><tbody>${attributionDemoRows.map((r,i)=>`<tr><td><span class="table-title">${r[0]}</span><small class="table-sub">文章 · 原创内容</small></td><td>${r[1]}<small class="table-sub">${r[2]}</small></td><td>¥${r[3]}</td><td><strong>${r[4]}</strong></td><td>${r[5]}</td><td class="positive">${r[6]}</td><td><span class="status-pill ${r[7]==='显著生效'?'success':'neutral'}">${r[7]}</span></td><td><button class="table-action" data-action="attribution-detail" data-index="${i}">归因报告</button></td></tr>`).join('')}</tbody></table></div></article><div class="demo-note mt-16">${icon('info')}离线演示模式 · 本页数据为内置样例，不代表真实监测结果。从后端地址登录后本页将改为真实数据。</div>`;
}
