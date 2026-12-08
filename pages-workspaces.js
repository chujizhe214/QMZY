function renderDiagnosis(){
  const actions='<span class="demo-note">'+icon('info')+'无需订阅，按次积分计费</span>';
  return `${pageHeading('品牌单次诊断','按需对任意品牌即时生成完整 AI 诊断报告，适合新品摸底与提案场景。',actions)}<div class="diagnosis-layout"><section class="card diagnosis-form"><h2>创建诊断任务</h2><p>完成 3 步配置，约 10 分钟生成首份诊断报告</p><div class="form-group"><label class="form-label">01 · 品牌信息</label><input class="input" id="diagnosis-brand" value="${state.brand.name}" placeholder="输入品牌名称"><div class="form-row" style="margin-top:9px"><select class="select" id="diagnosis-industry"><option>美妆个护</option><option>智能家居</option><option>母婴生活</option><option>食品饮料</option></select><input class="input" placeholder="竞品（选填）" value="澜汐 LANXI"></div></div><div class="form-group"><label class="form-label">02 · 监测范围 <small>已选 5 个引擎</small></label><div class="check-grid">${['豆包','DeepSeek','腾讯元宝','通义千问','文心一言'].map(e=>`<label class="check-card"><input class="checkbox" type="checkbox" checked>${e}</label>`).join('')}</div><div class="segmented mt-16"><button class="active">网页端 + APP 端</button><button>仅网页端</button></div></div><div class="form-group"><label class="form-label">03 · 诊断问题 <small>每行 1 个</small></label><textarea class="textarea" id="diagnosis-questions" rows="4">敏感肌修护精华怎么选？\n皮肤屏障受损用什么护肤品？\n换季泛红精华推荐</textarea><div class="form-help">留空可由 Agent 根据行业自动挖掘 20 个典型问题</div></div><button class="button primary large" style="width:100%" data-action="start-diagnosis">${icon('scan')}开始诊断 · 200 积分</button><p class="form-help" style="text-align:center">当前共享钱包余额 7,240 积分</p></section><section class="card diagnosis-preview"><h2>一份报告，看清品牌在 AI 中的真实处境</h2><p>基于中立账号真实提问，跨引擎、跨终端生成可溯源的品牌诊断。</p>${[['eye','AI 可见性与平均排名','品牌提及率、首位与 TOP3 推荐率'],['link','引用源与话语权阵地','高权重信源、内容缺口与原始快照'],['users','竞品差距与卡位格局','同榜对比、竞品内容策略与信源依赖'],['insight','可执行的优化建议','按优先级输出内容、信源与复测建议']].map(f=>`<div class="diagnosis-feature"><span>${icon(f[0])}</span><div><strong>${f[1]}</strong><small>${f[2]}</small></div></div>`).join('')}<div class="diagnosis-price"><span>单次诊断包含 5 引擎 × 2 终端<br>报告与原始快照支持导出</span><strong>200 <small style="font-size:10px">积分</small></strong></div></section></div>`;
}
function renderWorkspacesOffline(){
  const actions=`<button class="button" data-action="batch-report">${icon('download')}批量生成交付报告</button><button class="button primary" data-action="add-workspace">${icon('plus')}添加品牌</button>`;
  const all=[{...state.brand,score:'78.6',questions:'120',citation:'1,284',status:'监测正常'}];
  return `${pageHeading('多品牌工作台','在隔离的品牌空间中统一运营，共享积分钱包并批量交付报告。',actions)}<div class="brand-grid">${all.map((b,i)=>`<article class="card brand-card"><div class="brand-card-head"><span class="brand-avatar" style="background:${b.color};color:${b.ink}">${b.avatar}</span><div><h3>${b.name}</h3><p>${b.industry} · 独立数据空间</p></div><span class="status-pill ${i===1?'warning':'success'}" style="margin-left:auto">${b.status}</span></div><div class="brand-card-metrics"><div><strong>${b.score}</strong><small>AI 可见性</small></div><div><strong>${b.questions}</strong><small>监控问题</small></div><div><strong>${b.citation}</strong><small>引用次数</small></div></div><div class="brand-card-actions"><span class="subtle" style="font-size:9px">更新于 10:30</span><button class="button small ${b.name===state.brand.name?'soft':''}" data-action="enter-workspace" data-name="${b.name}">${b.name===state.brand.name?'当前工作台':'进入工作台'}${icon('chevron')}</button></div></article>`).join('')}</div><div class="main-grid equal-grid"><article class="card wallet-card"><h2 class="card-title">共享积分钱包</h2><p class="card-subtitle">所有品牌工作台共享，按任务透明结算</p><div class="wallet-value">7,240 <small style="font-size:12px">积分</small></div><p>本月已消耗 2,760 积分</p><button class="button" data-action="wallet-detail">查看消耗明细${icon('arrow')}</button></article><article class="card"><div class="card-header"><div><h2 class="card-title">对外交付报告</h2><p class="card-subtitle">汇总品牌监测、优化动作与归因结果</p></div><button class="card-link" data-action="batch-report">批量生成${icon('chevron')}</button></div><div class="card-body"><div class="check-list"><div class="check-row">${icon('file')}<span>${state.brand.name} · 11 月 GEO 月报</span><small>已生成</small></div></div></div></article></div><article class="card mt-16"><div class="card-header"><div><h2 class="card-title">权限与数据隔离</h2><p class="card-subtitle">品牌成员仅能访问所属工作台，所有操作完整留痕</p></div><button class="button small" data-action="permission-settings">${icon('settings')}管理成员权限</button></div><div class="card-body"><div class="grid grid-3"><div class="check-row">${icon('shield')}<span>品牌级数据隔离</span><small>已启用</small></div><div class="check-row">${icon('users')}<span>角色权限控制</span><small>5 种角色</small></div><div class="check-row">${icon('file')}<span>操作审计日志</span><small>完整留存</small></div></div></div></article>`;
}

/**
 * 在线版：卡片上的每个数字都来自 /api/overview 的真实聚合。
 * 没采集过的品牌就写「待采集」，只有演示样本的品牌单独标出来——
 * 不能出现「没接入豆包却有豆包数据」这种说不通的情况。
 */
function renderWorkspacesOnline(actions){
  const stats = API.brandStats;
  const cards = brands.map(b => {
    const overview = stats ? stats.get(b.id) : null;
    const metric = key => (overview?.metrics || []).find(m => m.key === key);
    const visibility = metric('visibility');
    const score = overview ? Number(visibility ? visibility.value : 0).toFixed(1) : '—';
    const questionCount = overview ? overview.questionCount : '—';
    const total = overview ? Number(overview.sampleSize) || 0 : 0;
    const seed = overview ? Number(overview.seedSample) || 0 : 0;
    const real = overview ? Number(overview.realSample) || 0 : 0;
    const status = !overview ? {cls:'', text:'加载中'}
      : real ? {cls:'success', text:'有真实采集'}
      : total ? {cls:'warning', text:'仅演示样本'}
      : {cls:'neutral', text:'待采集'};
    const foot = !overview ? '—' : (total ? `真实 ${real} · 演示 ${seed}` : '尚无采集记录');
    const active = b.id === state.brand.id;
    return `<article class="card brand-card"><div class="brand-card-head"><span class="brand-avatar" style="background:${b.color};color:${b.ink}">${b.avatar}</span><div><h3>${esc(b.name)}</h3><p>${esc(b.industry)} · 独立数据空间</p></div><span class="status-pill ${status.cls}" style="margin-left:auto">${status.text}</span></div><div class="brand-card-metrics"><div><strong>${score}</strong><small>AI 可见性</small></div><div><strong>${questionCount}</strong><small>监控问题</small></div><div><strong>${total}</strong><small>采集样本</small></div></div><div class="brand-card-actions"><span class="subtle" style="font-size:9px">${foot}</span><button class="button small ${active?'soft':''}" data-action="enter-workspace" data-name="${esc(b.name)}">${active?'当前工作台':'进入工作台'}${icon('chevron')}</button></div></article>`;
  }).join('');
  const wallet = `<article class="card wallet-card"><h2 class="card-title">共享积分钱包</h2><p class="card-subtitle">所有品牌工作台共享，按任务透明结算</p><div class="wallet-value">— <small style="font-size:12px">积分</small></div><p>当前环境未接入计费，余额不作展示 · ${brands.length} 个品牌共享</p><button class="button" data-action="wallet-detail">查看消耗明细${icon('arrow')}</button></article>`;
  const reports = `<article class="card"><div class="card-header"><div><h2 class="card-title">对外交付报告</h2><p class="card-subtitle">汇总品牌监测、优化动作与归因结果</p></div><button class="card-link" data-action="batch-report">批量生成${icon('chevron')}</button></div><div class="card-body"><div class="check-list">${brands.slice(0, 3).map(b => `<div class="check-row">${icon('file')}<span>${esc(b.name)} · 交付月报</span><small>待生成</small></div>`).join('')}</div></div></article>`;
  const permission = `<article class="card mt-16"><div class="card-header"><div><h2 class="card-title">权限与数据隔离</h2><p class="card-subtitle">品牌成员仅能访问所属工作台，所有操作完整留痕</p></div><button class="button small" data-action="permission-settings">${icon('settings')}管理成员权限</button></div><div class="card-body"><div class="grid grid-3"><div class="check-row">${icon('shield')}<span>品牌级数据隔离</span><small>已启用</small></div><div class="check-row">${icon('users')}<span>角色权限控制</span><small>按账号授权</small></div><div class="check-row">${icon('file')}<span>操作审计日志</span><small>完整留存</small></div></div></div></article>`;
  const empty = `<article class="card"><div class="card-body"><p>当前账号还没有品牌工作台，点右上角「添加品牌」创建第一个。</p></div></article>`;
  return `${pageHeading('多品牌工作台','在隔离的品牌空间中统一运营，共享积分钱包并批量交付报告。',actions)}${brands.length ? `<div class="brand-grid">${cards}</div>` : empty}<div class="main-grid equal-grid">${wallet}${reports}</div>${permission}<div class="demo-note mt-16">${icon('info')}卡片指标来自当前账号可见品牌的真实聚合结果；标记「仅演示样本」的品牌还没有调用过引擎。</div>`;
}

function renderWorkspaces(){
  const actions = `<button class="button" data-action="batch-report">${icon('download')}批量生成交付报告</button><button class="button primary" data-action="add-workspace">${icon('plus')}添加品牌</button>`;
  return API.online ? renderWorkspacesOnline(actions) : renderWorkspacesOffline();
}
