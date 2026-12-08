const rankingRows=[
  ['敏感肌修护精华怎么选？','护肤选购','1 / 5','豆包 · 网页','6','上升','11-17 10:12'],
  ['皮肤屏障受损用什么护肤品？','功效护肤','2 / 5','DeepSeek · APP','5','上升','11-17 10:08'],
  ['换季泛红精华推荐','场景推荐','3 / 5','腾讯元宝 · 网页','4','持平','11-17 09:56'],
  ['修护精华和保湿精华的区别','成分科普','4 / 5','通义千问 · APP','3','下降','11-17 09:48'],
  ['学生党平价修护精华推荐','人群选购','未上榜','文心一言 · 网页','0','下降','11-17 09:35'],
  ['精华可以天天使用吗？','使用方式','2 / 5','豆包 · APP','7','上升','11-17 09:28']
];
function monitoringContent(){
  if(state.monitorTab==='口碑监测')return sentimentContent();
  if(state.monitorTab==='引用源分析')return sourcesContent();
  if(state.monitorTab==='竞品监测')return competitorContent();
  if(state.monitorTab==='过程存证')return snapshotContent();
  return `<article class="card"><div class="card-body" style="padding-bottom:0"><div class="toolbar"><div class="search-input"><span>${icon('search')}</span><input class="input" placeholder="搜索监控问题" data-action="row-search"></div><select class="select"><option>全部场景</option><option>功效护肤</option><option>人群选购</option></select><select class="select"><option>全部引擎</option><option>豆包</option><option>DeepSeek</option></select><div class="spacer"></div><span class="demo-note">${icon('clock')}每日自动更新</span></div></div><div class="table-wrap"><table><thead><tr><th>监控问题</th><th>最佳 / 平均排名</th><th>引擎 / 终端</th><th>提及次数</th><th>7 日趋势</th><th>最后监测</th><th>操作</th></tr></thead><tbody>${rankingRows.map((r,i)=>`<tr data-search-row="${r[0]}"><td><span class="table-title">${r[0]}</span><small class="table-sub">${r[1]}</small></td><td><strong>${r[2]}</strong></td><td>${r[3]}</td><td>${r[4]}</td><td><span class="status-pill ${r[5]==='上升'?'success':r[5]==='下降'?'danger':'neutral'}">${r[5]==='上升'?icon('up',10):r[5]==='下降'?icon('down',10):''}${r[5]}</span></td><td class="muted">${r[6]}</td><td><button class="table-action" data-action="snapshot" data-index="${i}">查看快照</button></td></tr>`).join('')}</tbody></table></div></article>`;
}
function sentimentContent(){
  return `<div class="grid grid-2"><article class="card"><div class="card-header"><div><h3 class="card-title">AI 口碑情感分布</h3><p class="card-subtitle">基于 8,621 条品牌相关语义片段</p></div><span class="status-pill success">健康</span></div><div class="card-body"><div class="sentiment-layout"><div class="donut" style="background:conic-gradient(#188038 0 72%,#d9dce5 72% 93%,#d93025 93%)"><div class="donut-center"><strong>86.2</strong><small>口碑健康度</small></div></div><div class="donut-legend"><div class="donut-legend-row"><span><i style="background:#188038"></i>正面</span><strong>72%</strong></div><div class="donut-legend-row"><span><i style="background:#d9dce5"></i>中性</span><strong>21%</strong></div><div class="donut-legend-row"><span><i style="background:#d93025"></i>负面</span><strong>7%</strong></div></div></div><div class="risk-card"><strong>风险提醒：泛红加重相关表述增加</strong><p>近 7 天发现 4 条负面内容，其中 2 条来自同一原始网页，建议核查产品适用人群说明。</p><button class="table-action" data-action="risk-detail">查看传播路径 →</button></div></div></article><article class="card"><div class="card-header"><div><h3 class="card-title">AI 眼中的品牌印象</h3><p class="card-subtitle">高频印象词与关联标签</p></div><button class="card-link" data-action="export-report">导出分析${icon('download')}</button></div><div class="card-body"><div class="word-cloud"><span style="font-size:24px">温和修护</span><span style="font-size:14px">敏感肌</span><span style="font-size:19px">屏障修护</span><span style="font-size:12px">成分安心</span><span style="font-size:17px">泛红适用</span><span style="font-size:13px">性价比</span><span style="font-size:20px">舒缓</span><span style="font-size:11px">国货</span><span style="font-size:15px">清爽不黏腻</span><span style="font-size:12px">回购</span></div><p class="form-help">印象词由 AI 答案中的高频语义自动聚类，不代表平台主动定义的品牌标签。</p></div></article></div>`;
}
function sourcesContent(){
  const rows=[['知乎','问答社区','286','32.4%','+12','持续被引'],['搜狐网','综合门户','218','24.7%','+8','持续被引'],['微信公众号','自媒体','196','22.2%','+5','本期新增'],['什么值得买','垂直媒体','142','16.1%','+16','持续被引'],['品牌官网','自有内容','88','10.0%','-3','本期流失']];
  return `<article class="card"><div class="card-body"><div class="toolbar"><select class="select"><option>全部 AI 引擎</option><option>豆包</option><option>DeepSeek</option></select><select class="select"><option>全部信源类型</option><option>问答社区</option><option>综合门户</option></select><div class="spacer"></div><button class="button small" data-action="export-csv">${icon('download')}导出 CSV</button></div><div class="table-wrap"><table><thead><tr><th>信源平台</th><th>渠道类型</th><th>引用次数</th><th>引用占比</th><th>较上期</th><th>动态标记</th><th>操作</th></tr></thead><tbody>${rows.map((r,i)=>`<tr><td><div class="channel-name"><span class="channel-logo">${r[0][0]}</span><span class="table-title">${r[0]}</span></div></td><td>${r[1]}</td><td><strong>${r[2]}</strong></td><td><span class="mini-progress"><i style="width:${r[3]}"></i></span>${r[3]}</td><td class="${r[4].startsWith('+')?'positive':'negative'}">${r[4]}</td><td><span class="status-pill ${r[5]==='本期新增'?'info':r[5]==='本期流失'?'danger':'success'}">${r[5]}</span></td><td><button class="table-action" data-action="source-detail" data-index="${i}">引用明细</button></td></tr>`).join('')}</tbody></table></div></div></article>`;
}
function competitorContent(){
  const rows=[['1',state.brand.name,'78.6','64.8%','42.1%','21.4%','+2'],['2','澜汐 LANXI','72.4','59.2%','38.5%','19.1%','0'],['3','肌研社','65.7','51.6%','31.2%','16.8%','-1'],['4','悦芙','58.2','43.7%','26.8%','13.2%','+1']];
  return `<div class="stack"><article class="card"><div class="card-header"><div><h3 class="card-title">AI 推荐卡位对比</h3><p class="card-subtitle">同一问题、同一引擎与终端下的中立对比</p></div><button class="button small" data-action="competitor-settings">${icon('settings')}管理竞品</button></div><div class="card-body">${lineChart([{color:'#1a73e8',data:[48,51,55,58,57,65,71,78.6]},{color:'#f9ab00',data:[58,57,61,60,64,66,68,72.4]},{color:'#188038',data:[54,50,52,57,59,61,63,65.7]}])}<div class="chart-legend"><span class="legend-item"><i style="background:#1a73e8"></i>${state.brand.name}</span><span class="legend-item"><i style="background:#f9ab00"></i>澜汐</span><span class="legend-item"><i style="background:#188038"></i>肌研社</span></div></div></article><article class="card"><div class="table-wrap"><table><thead><tr><th>品牌排名</th><th>AI 可见性</th><th>提及率</th><th>TOP3 推荐率</th><th>卡位占比</th><th>排名变化</th><th>对标分析</th></tr></thead><tbody>${rows.map((r,i)=>`<tr><td><span class="rank-number top">${r[0]}</span><strong>${r[1]}</strong>${i===0?'<span class="recommend-tag">本品</span>':''}</td><td><strong>${r[2]}</strong></td><td>${r[3]}</td><td>${r[4]}</td><td>${r[5]}</td><td class="${r[6].startsWith('+')?'positive':r[6].startsWith('-')?'negative':'muted'}">${r[6]==='0'?'—':r[6]+' 位'}</td><td><button class="table-action" data-route="insights">查看差距</button></td></tr>`).join('')}</tbody></table></div></article></div>`;
}
function snapshotContent(){
  const snaps=[['敏感肌修护精华怎么选？','豆包 · 网页端','11-17 10:12'],['皮肤屏障受损用什么护肤品？','DeepSeek · APP','11-17 10:08'],['换季泛红精华推荐','腾讯元宝 · 网页端','11-17 09:56'],['修护精华和保湿精华的区别','通义千问 · APP','11-17 09:48'],['学生党平价修护精华推荐','文心一言 · 网页端','11-17 09:35'],['精华可以天天使用吗？','豆包 · APP','11-17 09:28']];
  return `<div class="snapshot-grid">${snaps.map((s,i)=>`<article class="snapshot-card"><div class="snapshot-preview"><div class="fake-question">Q：${s[0]}</div><div class="fake-answer"></div><span class="status-pill success" style="position:absolute;right:8px;bottom:8px">${icon('shield',10)}已存证</span></div><div class="snapshot-info"><strong>${s[1]}</strong><p>${s[2]} · 哈希 ${['8F2A','D913','72BC','E5A1','9C44','B710'][i]}</p><button class="button small" data-action="snapshot" data-index="${i}">${icon('play')}回放与快照</button></div></article>`).join('')}</div><article class="card mt-16"><div class="card-header"><div><h3 class="card-title">审计日志</h3><p class="card-subtitle">监测链路全程留痕，支持导出与项目验收</p></div><button class="card-link" data-action="export-report">导出日志${icon('download')}</button></div><div class="card-body"><div class="audit-log">10:12:08 &nbsp; NODE-SH-023 &nbsp; 完成豆包网页端问答采集<br>10:12:09 &nbsp; EVIDENCE-01 &nbsp; 原始回答及引用链接加密存证<br>10:12:10 &nbsp; PARSER-V4 &nbsp;&nbsp; 品牌实体归一与推荐位识别完成<br>10:12:10 &nbsp; SYSTEM &nbsp;&nbsp;&nbsp;&nbsp;&nbsp; 数据写入品牌工作台：${state.brand.name}</div></div></article>`;
}
function renderMonitoring(){
  if (API.online) return workspaceMonitoring();
  const actions=`${dateSelect()}<div class="segmented">${['全部终端','网页端','APP 端'].map(x=>`<button class="${state.terminal===x?'active':''}" data-action="terminal" data-value="${x}">${x}</button>`).join('')}</div><button class="button primary" data-action="monitor-config">${icon('plus')}配置监控</button>`;
  const metrics=`<section class="grid grid-4">${metricCard('监控问题','120','个','+6','radar','purple',[90,95,98,105,108,111,114,120])}${metricCard('品牌提及率','64.8','%','+8.2%','eye','teal',[42,46,45,51,55,58,61,65])}${metricCard('首位推荐率','23.7','%','+3.1%','trophy','orange',[15,16,17,19,18,20,22,24])}${metricCard('有效引用源','186','个','+12','link','blue',[141,145,150,158,163,169,174,186])}</section>`;
  return `${pageHeading('中立监测','中立账号模拟真实用户提问，分引擎、分终端还原品牌真实表现。',actions)}${metrics}<div class="mt-20">${tabs(['排名监测','口碑监测','引用源分析','竞品监测','过程存证'],state.monitorTab,'monitor-tab')}</div>${monitoringContent()}`;
}

function workspaceMonitoring() {
  const action = canOperate() ? `<button class="button" data-action="engine-settings">${icon('key')}引擎接入</button><button class="button primary" data-action="monitor-config">${icon('plus')}配置监控</button>` : '';
  const rows = API.questions.map(question => {
    const seeds = Number(question.seedSample) || 0;
    const reals = Number(question.realSample) || 0;
    const label = question.pendingCollection
      ? '<span class="status-pill neutral">待采集</span>'
      : reals > 0 && seeds === 0
        ? '<span class="status-pill success">真实样本</span>'
        : seeds > 0 && reals === 0
          ? '<span class="status-pill neutral">演示样本</span>'
          : '<span class="status-pill warning">混合样本</span>';
    const basis = question.pendingCollection ? '' : `<small class="table-sub">${reals > 0 ? reals + ' 真实' : ''}${reals > 0 && seeds > 0 ? ' / ' : ''}${seeds > 0 ? seeds + ' 演示' : ''}</small>`;
    return `<tr data-search-row="${esc(question.text)}">
    <td><strong class="table-title">${esc(question.text)}</strong><small class="table-sub">${esc(question.category)}</small></td>
    <td>${question.avgRank > 0 ? question.avgRank : '—'}</td><td>${question.pendingCollection ? '—' : `${question.mentionRate}%`}</td>
    <td>${question.pendingCollection ? '—' : `${question.top3Rate}%`}</td>
    <td>${label}${basis}</td><td><button class="table-action" data-action="collected-responses" data-id="${question.id}">原始回答</button>
    ${canOperate() ? `<button class="table-action" data-action="collect" data-id="${question.id}">采集</button>` : ''}</td></tr>`;
  }).join('');
  return `${pageHeading('中立监测', '按品牌维护监控问题，查看每个问题的采集状态与由回答聚合出的指标。', action)}
    <article class="card"><div class="card-body"><div class="toolbar"><div class="search-input"><input class="input" data-action="row-search" placeholder="搜索监控问题" aria-label="搜索监控问题"></div><div class="spacer"></div><span class="form-help">共 ${API.questions.length} 条问题</span></div>
    ${rows ? `<div class="table-wrap"><table><thead><tr><th>问题</th><th>平均排名</th><th>提及率</th><th>TOP3 推荐率</th><th>结果状态</th><th>操作</th></tr></thead><tbody>${rows}</tbody></table></div>` : '<div class="empty-state">当前品牌暂无监控问题。</div>'}</div></article>`;
}
