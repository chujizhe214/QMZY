function renderOverview(){
  if (API.online) return workspaceOverview();
  const actions=API.online ? '' : `${dateSelect()}<button class="button" data-action="export-report">${icon('download')}导出报告</button><button class="button primary" data-route="diagnosis">${icon('plus')}新建诊断</button>`;
  const metrics=`<section class="grid grid-4">${metricCard('AI 可见性','78.6','分','+12.4%','eye','purple',[45,48,52,50,59,64,69,78],'visibility')}${metricCard('品牌提及率','64.8','%','+8.2%','radar','teal',[42,46,45,51,55,58,61,65],'mention')}${metricCard('TOP3 推荐率','42.1','%','+5.7%','trophy','orange',[28,31,30,35,34,38,39,42],'top3')}${metricCard('口碑健康度','86.2','分','+2.6%','heart','blue',[77,79,81,80,82,83,85,86],'health')}</section>`;
  const trend=`<article class="card"><div class="card-header"><div><h2 class="card-title">AI 可见性趋势</h2><p class="card-subtitle">综合 5 大引擎、网页端与 APP 端监测结果</p></div><div class="chart-legend"><span class="legend-item"><i style="background:#1a73e8"></i>${state.brand.name}</span><span class="legend-item"><i style="background:#b9beca"></i>行业均值</span></div></div><div class="card-body chart-wrap">${lineChart([{color:'#1a73e8',data:[48,51,55,58,57,65,71,78.6]},{color:'#b9beca',data:[45,47,48,50,49,51,52,54]}])}</div></article>`;
  const engines=[['豆包',82.4,92],['DeepSeek',79.8,86],['腾讯元宝',76.5,79],['通义千问',74.2,74],['文心一言',71.9,68]];
  const engineCard=`<article class="card"><div class="card-header"><div><h2 class="card-title">引擎可见性</h2><p class="card-subtitle">各 AI 平台综合表现</p></div><button class="card-link" data-route="monitoring">详情${icon('chevron')}</button></div><div class="card-body"><div class="engine-list">${engines.map((e,i)=>`<div class="engine-row">${engineLogo(e[0])}<div><div class="engine-name"><span>${e[0]}</span><small>${i===0?'表现最佳':''}</small></div><div class="engine-bar"><i style="width:${e[2]}%;background:${engineColors[e[0]]}"></i></div></div><strong class="engine-score">${e[1]}</strong></div>`).join('')}</div></div></article>`;
  const loop=[['monitoring','01','中立监测','排名 · 口碑 · 引用源'],['insights','02','洞察分析','诊断 · 话题 · 竞品'],['writing','03','循证写作','事实可核验的稿件'],['distribution','04','精准发稿','高采信渠道分发'],['attribution','05','效果归因','引用回流 · ROI 复盘']];
  const loopCard=`<article class="card"><div class="card-header"><div><h2 class="card-title">GEO 优化闭环</h2><p class="card-subtitle">从数据发现问题，以效果验证每一次优化</p></div><span class="status-pill success"><i></i>运行正常</span></div><div class="loop-strip">${loop.filter(x => routeAllowed(x[0])).map(x=>`<button class="loop-step" data-route="${x[0]}"><span class="loop-number">${x[1]}</span><strong>${x[2]}</strong><small>${x[3]}</small></button>`).join('')}</div></article>`;
  const insights=[['alert','var(--red-soft)','var(--red)','TOP3 推荐率环比下滑','“敏感肌精华怎么选”在 DeepSeek 下降 2 位，竞品新增 3 条高权重信源。','insights'],['link','var(--primary-soft)','var(--primary)','发现高价值信源缺口','知乎专业回答在豆包引用占比达 32%，当前品牌覆盖不足。','distribution'],['sparkles','var(--teal-soft)','var(--teal)','3 个蓝海话题待覆盖','“屏障修护”相关长尾问题提问量上升，竞争度较低。','writing']];
  const insightCard=`<article class="card"><div class="card-header"><div><h2 class="card-title">今日智能洞察</h2><p class="card-subtitle">Agent 从 12,480 条答案中发现 3 项机会</p></div><span class="status-pill purple">AI 分析</span></div><div class="card-body"><div class="insight-list">${insights.map(x=>`<div class="insight-item" data-route="${x[5]}"><span class="insight-mark" style="background:${x[1]};color:${x[2]}">${icon(x[0])}</span><div class="insight-copy"><strong>${x[3]}</strong><p>${x[4]}</p></div>${icon('chevron')}</div>`).join('')}</div></div></article>`;
  const competitors=[['1',state.brand.name,'本品','78.6','64.8%','42.1%','+12.4%'],['2','澜汐 LANXI','竞品','72.4','59.2%','38.5%','+6.8%'],['3','肌研社','竞品','65.7','51.6%','31.2%','+2.1%'],['4','悦芙','竞品','58.2','43.7%','26.8%','-1.4%']];
  const competitorCard=`<article class="card"><div class="card-header"><div><h2 class="card-title">品牌竞争格局</h2><p class="card-subtitle">同一监控问题集下的品牌曝光对比</p></div><button class="card-link" data-route="monitoring">完整榜单${icon('chevron')}</button></div><div class="table-wrap"><table><thead><tr><th>排名 / 品牌</th><th>可见性</th><th>提及率</th><th>TOP3 推荐率</th><th>环比变化</th></tr></thead><tbody>${competitors.map((x,i)=>`<tr><td><span class="rank-number ${i<3?'top':''}">${x[0]}</span><span class="table-title">${x[1]}</span>${x[2]==='本品'?'<span class="recommend-tag">本品</span>':''}</td><td><strong>${x[3]}</strong></td><td>${x[4]}</td><td>${x[5]}</td><td class="${x[6].startsWith('+')?'positive':'negative'}">${x[6]}</td></tr>`).join('')}</tbody></table></div></article>`;
  const sources=[['权威媒体',34,'#1a73e8'],['问答社区',27,'#188038'],['品牌官网',21,'#1a73e8'],['垂直媒体',12,'#f9ab00'],['其他',6,'#d9dce5']];
  const sourceCard=`<article class="card"><div class="card-header"><div><h2 class="card-title">引用源构成</h2><p class="card-subtitle">共追踪到 1,284 次有效引用</p></div><button class="icon-button" data-action="export-csv" aria-label="导出引用源">${icon('download')}</button></div><div class="card-body"><div class="donut-layout"><div class="donut" style="background:conic-gradient(#1a73e8 0 34%,#188038 34% 61%,#a142f4 61% 82%,#f9ab00 82% 94%,#dadce0 94%)"><div class="donut-center"><strong>1,284</strong><small>总引用次数</small></div></div><div class="donut-legend">${sources.map(s=>`<div class="donut-legend-row"><span><i style="background:${s[2]}"></i>${s[0]}</span><strong>${s[1]}%</strong></div>`).join('')}</div></div></div></article>`;
  return `${pageHeading(`早上好，林晓`,`这是 ${state.brand.name} 在 AI 生态中的最新表现，数据已完成日级更新。`,actions)}${metrics}<div class="main-grid">${trend}${engineCard}</div><div class="mt-16">${loopCard}</div><div class="main-grid equal-grid"><div class="stack">${insightCard}${competitorCard}</div><div class="stack">${sourceCard}<article class="card"><div class="card-header"><div><h2 class="card-title">监测覆盖</h2><p class="card-subtitle">中立节点持续还原真实用户问答</p></div><span class="status-pill success"><i></i>99.5% 可用</span></div><div class="card-body"><div class="grid grid-3"><div><strong style="font-size:20px">120</strong><small class="table-sub">监控问题</small></div><div><strong style="font-size:20px">5 × 2</strong><small class="table-sub">引擎 × 终端</small></div><div><strong style="font-size:20px">12,480</strong><small class="table-sub">本期答案样本</small></div></div></div></article></div></div><div class="demo-note mt-16">${icon('info')}产品原型 · 页面数据仅用于演示，不代表真实监测结果</div>`;
}

function workspaceOverview() {
  const o = state.overview;
  const actions = `${dateSelect()}<button class="button" data-action="refresh-overview">${icon('refresh')}刷新指标</button><button class="button primary" data-action="collect">${icon('play')}立即采集</button>`;
  const heading = desc => pageHeading(`${esc(state.brand.name)}工作台`, desc, actions);

  if (!o) {
    return `${heading('正在读取真实采集数据…')}<article class="card"><div class="card-body"><p class="table-sub">指标加载中，请稍候。</p></div></article>`;
  }

  const metricMap = {};
  (o.metrics || []).forEach(item => { metricMap[item.key] = item; });
  const sample = Number(o.sampleSize) || 0;
  const seedSample = Number(o.seedSample) || 0;
  const realSample = Number(o.realSample) || 0;
  const hasData = !!o.hasRealData;
  const points = (o.trendPoints || []).map(p => Number(p.mentionRate));
  const spark = points.length >= 2 ? points : null;

  const deltaOf = key => {
    const item = metricMap[key];
    if (!o.hasComparison || !item) return '';
    return `${item.delta > 0 ? '+' : ''}${item.delta}${item.unit === '%' ? '%' : ''}`;
  };
  const valueOf = key => {
    const item = metricMap[key];
    return (!item || !hasData) ? '—' : String(item.value);
  };

  const metrics = `<section class="grid grid-4">
${metricCard('AI 可见性', valueOf('visibility'), '分', deltaOf('visibility'), 'eye', 'purple', spark, 'visibility')}
${metricCard('品牌提及率', valueOf('mention'), '%', deltaOf('mention'), 'radar', 'teal', spark, 'mention')}
${metricCard('TOP3 推荐率', valueOf('top3'), '%', deltaOf('top3'), 'trophy', 'orange', spark, 'top3')}
${metricCard('口碑健康度', valueOf('health'), '分', deltaOf('health'), 'heart', 'blue', spark, 'health')}
</section>`;

  const trendInner = points.length >= 2
    ? lineChart([{ color: '#1a73e8', data: points }], (o.trendPoints || []).map(p => p.date.slice(5)), 100)
    : `<p class="table-sub">当前只有 ${points.length} 个采样日。连续两天以上采集后趋势图会自动展开，这里不做任何插值。</p>`;
  const trend = `<article class="card"><div class="card-header"><div><h2 class="card-title">${icon('activity',16)}提及率趋势</h2><p class="card-subtitle">按采集日聚合 · ${points.length} 个采样日</p></div></div><div class="card-body${points.length >= 2 ? ' chart-wrap' : ''}">${trendInner}</div></article>`;

  const palette = ['#1a73e8', '#188038', '#1a73e8', '#f9ab00', '#8b5cf6'];
  const engineRows = (o.engines || []).map((e, i) => {
    const score = Number(e.score) || 0;
    return `<div class="engine-row">${engineLogo(e.name)}<div><div class="engine-name"><span>${esc(e.name)}</span><small>${i === 0 ? '表现最佳' : ''}</small></div><div class="engine-bar"><i style="width:${Math.max(3, Math.min(100, score))}%;background:${palette[i % palette.length]}"></i></div></div><strong class="engine-score">${score}</strong></div>`;
  }).join('');
  const engineCard = `<article class="card"><div class="card-header"><div><h2 class="card-title">${icon('globe',16)}引擎可见性</h2><p class="card-subtitle">各平台真实回答的聚合表现</p></div></div><div class="card-body">${engineRows ? `<div class="engine-list">${engineRows}</div>` : '<p class="table-sub">尚未采集任何引擎数据。</p>'}</div></article>`;

  const compRows = (o.competitors || []).map((c, i) => `<tr><td><span class="rank-number ${i < 3 ? 'top' : ''}">${c.rank}</span><span class="table-title">${esc(c.name)}</span>${c.self ? '<span class="recommend-tag">本品</span>' : ''}</td><td><strong>${c.visibility}%</strong></td><td>${c.mention}</td><td>${c.hasData ? '已出现' : '未出现'}</td></tr>`).join('');
  const competitorCard = `<article class="card"><div class="card-header"><div><h2 class="card-title">${icon('barChart',16)}品牌竞争格局</h2><p class="card-subtitle">同一批回答中各品牌的声量占比</p></div></div><div class="table-wrap"><table><thead><tr><th>排名 / 品牌</th><th>声量份额</th><th>被提及次数</th><th>采集状态</th></tr></thead><tbody>${compRows || '<tr><td colspan="4" class="table-sub">尚未采集数据</td></tr>'}</tbody></table></div></article>`;

  const channels = o.channels || [];
  const totalRefs = channels.reduce((sum, c) => sum + (Number(c.count) || 0), 0);
  let acc = 0;
  const segments = channels.map((c, i) => {
    const from = acc;
    acc = Math.min(100, acc + (Number(c.share) || 0));
    return `${palette[i % palette.length]} ${from}% ${acc}%`;
  }).join(',');
  const donutInner = channels.length
    ? `<div class="donut-layout"><div class="donut" style="background:conic-gradient(${segments})"><div class="donut-center"><strong>${totalRefs}</strong><small>总引用次数</small></div></div><div class="donut-legend">${channels.map((c, i) => `<div class="donut-legend-row"><span><i style="background:${palette[i % palette.length]}"></i>${esc(c.type)}</span><strong>${c.share}%</strong></div>`).join('')}</div></div>`
    : '<p class="table-sub">尚未解析到引用源。回答中出现的链接与引擎检索结果会记录在这里。</p>';
  const sourceCard = `<article class="card"><div class="card-header"><div><h2 class="card-title">${icon('link',16)}引用源构成</h2><p class="card-subtitle">共追踪到 ${totalRefs} 次有效引用</p></div></div><div class="card-body">${donutInner}</div></article>`;

  const coverageCard = `<article class="card"><div class="card-header"><div><h2 class="card-title">${icon('database',16)}采集覆盖</h2><p class="card-subtitle">真实调用与样本量</p></div><span class="status-pill ${sample ? 'success' : ''}"><i></i>${sample ? '运行中' : '待采集'}</span></div><div class="card-body"><div class="grid grid-3"><div><strong style="font-size:20px">${o.questionCount || 0}</strong><small class="table-sub">监控问题</small></div><div><strong style="font-size:20px">${(o.engines || []).length}</strong><small class="table-sub">已采集引擎</small></div><div><strong style="font-size:20px">${sample}</strong><small class="table-sub">本期答案样本</small></div></div></div></article>`;

  const insights = [];
  if (!hasData) {
    insights.push(['info', 'var(--primary-soft)', 'var(--primary)', '尚无采集样本', '点击右上角「立即采集」，系统会真实调用已配置的引擎。采集完成后本页所有指标均由真实回答算出。', 'monitoring']);
  } else {
    const mention = Number(metricMap.mention?.value) || 0;
    const top3 = Number(metricMap.top3?.value) || 0;
    const health = Number(metricMap.health?.value) || 0;
    if (mention > top3) insights.push(['alert', 'var(--red-soft)', 'var(--red)', '被提及但未进首选位', `提及率 ${mention}% 高于 TOP3 推荐率 ${top3}%，说明品牌常被提到却没有进入首选推荐。`, 'insights']);
    if (top3 < 30) insights.push(['target', 'var(--primary-soft)', 'var(--primary)', '推荐位次有提升空间', `TOP3 推荐率 ${top3}%，低于 30%。可优先优化高价值问题的答案结构。`, 'insights']);
    if (health < 70) insights.push(['shield', 'var(--teal-soft)', 'var(--teal)', '口碑健康度偏低', `健康度 ${health} 分，负面或中性提及占比偏高，建议回到引用源核对。`, 'insights']);
    if (!insights.length) insights.push(['check', 'var(--teal-soft)', 'var(--teal)', '各项指标处于健康区间', `样本 ${sample} 条，提及率 ${mention}%，TOP3 ${top3}%，健康度 ${health} 分。`, 'insights']);
  }
  const insightCard = `<article class="card"><div class="card-header"><div><h2 class="card-title">数据洞察</h2><p class="card-subtitle">基于 ${sample} 条真实回答自动判定</p></div><span class="status-pill purple">规则引擎</span></div><div class="card-body"><div class="insight-list">${insights.map(x => `<div class="insight-item" data-route="${x[5]}"><span class="insight-mark" style="background:${x[1]};color:${x[2]}">${icon(x[0])}</span><div class="insight-copy"><strong>${x[3]}</strong><p>${x[4]}</p></div>${icon('chevron')}</div>`).join('')}</div></div></article>`;

  const loop = [['monitoring', '01', '中立监测', '排名 · 口碑 · 引用源'], ['insights', '02', '洞察分析', '诊断 · 话题 · 竞品'], ['writing', '03', '循证写作', '事实可核验的稿件'], ['distribution', '04', '精准发稿', '高采信渠道分发'], ['attribution', '05', '效果归因', '引用回流 · ROI 复盘']];
  const loopCard = `<article class="card"><div class="card-header"><div><h2 class="card-title">GEO 优化闭环</h2><p class="card-subtitle">从数据发现问题，以效果验证每一次优化</p></div><span class="status-pill ${sample ? 'success' : ''}"><i></i>${sample ? '运行正常' : '待采集'}</span></div><div class="loop-strip">${loop.filter(x => routeAllowed(x[0])).map(x => `<button class="loop-step" data-route="${x[0]}"><span class="loop-number">${x[1]}</span><strong>${x[2]}</strong><small>${x[3]}</small></button>`).join('')}</div></article>`;

  // 样本来源必须说清楚：演示样本是生成的文本，不是调用引擎回来的回答，不能混在“真实采集”里说
  const sourceText = seedSample
    ? `样本 ${sample} 条，其中真实调用 ${realSample} 条、演示样本 ${seedSample} 条（演示样本不调用引擎，只用于跑通聚合链路）`
    : `样本 ${sample} 条，全部来自真实调用`;
  const note = `<div class="demo-note mt-16">${icon('info')}本页指标由原始回答聚合得出：${sourceText}。${o.hasComparison ? '环比为与上一等长周期的对比。' : '尚无上一周期数据，暂不显示环比。'}</div>`;

  return `${heading(`数据截至 ${new Date().toLocaleString('zh-CN')} · 样本 ${sample} 条${seedSample ? `（演示 ${seedSample}）` : ''}`)}${metrics}<div class="main-grid">${trend}${engineCard}</div><div class="mt-16">${loopCard}</div><div class="main-grid equal-grid"><div class="stack">${insightCard}${competitorCard}</div><div class="stack">${sourceCard}${coverageCard}</div></div>${note}`;
}
