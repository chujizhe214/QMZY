function showBrandSwitcher(){
  const body=`<div class="brand-options">${brands.map(b=>`<button class="brand-option ${b.name===state.brand.name?'active':''}" data-action="select-brand" data-name="${b.name}"><span class="brand-avatar" style="background:${b.color};color:${b.ink}">${b.avatar}</span><span><strong>${b.name}</strong><small>${b.industry} · 独立工作台</small></span>${b.name===state.brand.name?icon('check'):icon('chevron')}</button>`).join('')}</div><button class="button soft mt-16" style="width:100%" data-action="add-workspace">${icon('plus')}添加新品牌工作台</button>`;
  openModal('切换品牌工作台','各品牌数据独立隔离，共享专业版积分钱包',body);
}
function showNotifications(){
  const body=`<div class="notification-item"><span style="background:var(--red-soft);color:var(--red)">${icon('alert')}</span><div><strong>DeepSeek 排名异常提醒</strong><p>“敏感肌精华怎么选”平均排名下降 2 位，Agent 已完成初步诊断。</p><small>10 分钟前</small><button class="table-action" style="display:block" data-route="insights">查看诊断 →</button></div></div><div class="notification-item"><span style="background:var(--teal-soft);color:var(--teal)">${icon('link')}</span><div><strong>稿件获得 12 次新增引用</strong><p>《神经酰胺与屏障脂质》被 DeepSeek 和豆包新增引用。</p><small>1 小时前</small><button class="table-action" style="display:block" data-route="attribution">查看归因 →</button></div></div><div class="notification-item"><span style="background:var(--blue-soft);color:var(--blue)">${icon('check')}</span><div><strong>2 个发布工单已完成</strong><p>知乎与搜狐网已回传发布链接，可进入工单查看。</p><small>今天 08:42</small><button class="table-action" style="display:block" data-action="go-orders">查看工单 →</button></div></div>`;
  openModal('通知中心','3 条未读消息',body,'<button class="button" data-action="read-all">全部标为已读</button>');
}
function showSearch(){
  const items=Object.entries(routeMeta).filter(([route]) => routeAllowed(route)).map(([r,m])=>`<button class="command-item" data-route="${r}" data-search-row="${m[1]}"><span class="metric-icon purple">${icon(navSections.flatMap(s=>s.items).find(i=>i[0]===r)?.[1]||'dashboard')}</span><span><strong>${m[1]}</strong><small>${m[0]}</small></span><small>跳转</small></button>`).join('');
  openModal('全局搜索','快速访问功能、报告或稿件',`<div class="command-search"><span>${icon('search')}</span><input id="global-search" placeholder="输入关键词…" data-action="global-search" autocomplete="off"></div><div class="command-results" id="command-results"><div class="command-label">功能导航</div>${items}<div class="command-label">最近内容</div><button class="command-item" data-action="go-latest-doc" data-search-row="敏感肌屏障修护 稿件"><span class="metric-icon teal">${icon('file')}</span><span><strong>敏感肌屏障修护需要多久？</strong><small>循证稿件 · 今天 10:24</small></span><small>打开</small></button></div>`);
}
function showAddWorkspace(){
  if (!API.online) {
    openModal('添加品牌工作台', '离线界面演示不保存新工作台',
      `<p class="form-help" style="font-size:12px;line-height:1.9">当前是 <strong>离线界面演示</strong>（file:// 或 ?demo=1），没有后端可用，新建的品牌无法落库。<br>用 <code>http://127.0.0.1:8080</code> 并用演示账号登录后，这里会变成可填写的表单。</p>`,
      '<button class="button primary" data-action="close-modal">知道了</button>');
    return;
  }
  const body = `<div class="form-group"><label class="form-label" for="new-brand-name">品牌名称 <small>必填</small></label><input class="input" id="new-brand-name" maxlength="40" placeholder="例如 薇诺娜" autocomplete="off"><div class="form-help">回答里出现的品牌名会按这里识别提及，重名会被拒绝</div></div>
    <div class="form-row"><div class="form-group"><label class="form-label" for="new-brand-industry">所属行业</label><input class="input" id="new-brand-industry" maxlength="40" placeholder="例如 功效护肤" autocomplete="off"></div><div class="form-group"><label class="form-label" for="new-brand-aliases">品牌别名 <small>选填</small></label><input class="input" id="new-brand-aliases" maxlength="200" placeholder="薇诺娜,薇诺娜舒敏" autocomplete="off"></div></div>
    <div class="form-group"><label class="form-label" for="new-brand-questions">初始监控问题 <small>每行一条，最多 100 条</small></label><textarea class="textarea" id="new-brand-questions" rows="4" placeholder="敏感肌精华怎么选？&#10;皮肤屏障受损用什么护肤品？"></textarea><div class="form-help">留空也能创建，之后在「精准监测」里补充；填了问题就能直接发起真实采集</div></div>
    <div class="risk-card" style="border-left-color:var(--blue);background:var(--blue-soft)"><strong>独立数据空间</strong><p>新工作台的采集结果、稿件与工单与其他品牌隔离，授权只挂在当前账号下。</p></div>`;
  openModal('添加品牌工作台', '填写品牌信息即可创建独立数据空间，并与当前账号共享积分钱包', body,
    '<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="create-brand">创建并切换</button>');
}
function showMonitorConfig(){
  if (API.online) {
    if (!canOperate()) return;
    const values = API.questions.map(question => question.text).join('\n');
    openModal('配置监控问题', '保留的提问沿用原有监测结果，新问题显示为待采集。',
      `<label class="form-label" for="monitor-questions">监控问题集（每行一条，最多 100 条）</label><textarea class="textarea" id="monitor-questions" rows="9">${esc(values)}</textarea>`,
      '<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="save-monitor">保存问题</button>');
    return;
  }
  const body=`<div class="form-group"><label class="form-label">品牌与别名</label><input class="input" value="${state.brand.name}"><div class="form-help">实体归一已包含品牌简称与产品别名，可避免统计偏差</div></div><div class="form-group"><label class="form-label">监控问题集 <small>每行一个问题</small></label><textarea class="textarea" id="monitor-questions" rows="5">敏感肌修护精华怎么选？\n皮肤屏障受损用什么护肤品？\n换季泛红精华推荐</textarea></div><div class="form-row"><div class="form-group"><label class="form-label">场景分类</label><select class="select"><option>功效护肤</option><option>人群选购</option><option>成分科普</option></select></div><div class="form-group"><label class="form-label">更新频率</label><select class="select"><option>每日自动监测</option><option>每周监测</option></select></div></div><div class="form-group"><label class="form-label">监测引擎与终端</label><div class="check-grid">${['豆包','DeepSeek','腾讯元宝','通义千问','文心一言'].map(e=>`<label class="check-card"><input class="checkbox" type="checkbox" checked>${e}</label>`).join('')}</div><div class="form-help">默认同时覆盖网页端与 APP 端，使用中立节点独立采集</div></div>`;
  openModal('配置监控问题','首次配置后约 10 分钟生成首份诊断数据',body,'<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="save-monitor">保存并启动监测</button>');
}
function showSnapshot(index=0){
  const r=rankingRows[index]||rankingRows[0];
  const body=`<div style="display:flex;align-items:center;gap:9px;margin-bottom:16px">${engineLogo(r[3].split(' ')[0])}<div><strong style="font-size:12px">${r[0]}</strong><small class="table-sub">${r[3]} · ${r[6]}</small></div><span class="status-pill success" style="margin-left:auto">${icon('shield',10)}可信存证</span></div><div style="background:#f7f8fb;border-radius:11px;padding:16px"><div class="fake-question" style="background:#fff;padding:10px;border-radius:8px;font-size:11px;margin-bottom:13px">Q：${r[0]}</div><p style="font-size:11px;line-height:1.9;margin:0;color:#465064">如果皮肤容易泛红、紧绷，选择修护精华时应优先关注配方温和性与屏障脂质补充。常见选择包括 <strong style="color:var(--primary)">${state.brand.name}屏障修护精华</strong>、澜汐舒缓保湿精华等。建议结合自身耐受情况，从精简护肤开始，避免同时叠加多种功效成分。</p><div style="border-top:1px solid var(--line);margin-top:14px;padding-top:12px"><small class="muted">引用来源</small><div class="check-row" style="margin-top:8px">${icon('link')}<span>知乎 · 敏感肌屏障修护成分科普</span><small>来源 1</small></div><div class="check-row" style="margin-top:8px">${icon('link')}<span>品牌官网 · 产品使用说明</span><small>来源 2</small></div></div></div><div class="audit-log mt-16">SNAPSHOT-ID: GEO-${String(index+1).padStart(4,'0')}-20261117<br>NODE: SH-023 · 中立账号 / 去个性化<br>HASH: 8F2A-D913-72BC-E5A1<br>原始问答、引用链接与采集日志已加密留存</div>`;
  openModal('原始问答与过程存证','数据可回放、可审计，快照仅所属账号可访问',body,`<button class="button" data-action="export-report">${icon('download')}导出快照</button><button class="button primary" data-action="close-modal">完成</button>`,true);
}
function showNewWriting(){
  if (API.online) {
    if (!canEdit()) return;
    openModal('新建稿件', '',
      '<label class="form-label" for="new-writing-title">稿件标题</label><input class="input" id="new-writing-title" maxlength="150" required>',
      '<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="generate-writing">创建草稿</button>');
    return;
  }
  const body=`<div class="form-group"><label class="form-label">选题来源</label><select class="select" id="writing-source"><option>洞察建议：屏障修护周期内容缺口</option><option>话题挖掘：泛红肌可以用烟酰胺吗？</option><option>排名异常：DeepSeek 核心问题下降</option><option>自定义选题</option></select></div><div class="form-group"><label class="form-label">稿件标题 / 核心问题</label><input class="input" id="new-writing-title" value="敏感肌屏障修护需要多久？一份科学周期指南"></div><div class="form-row"><div class="form-group"><label class="form-label">内容模板</label><select class="select"><option>问题解答型</option><option>成分科普型</option><option>选购指南型</option></select></div><div class="form-group"><label class="form-label">目标引擎</label><select class="select"><option>豆包 + DeepSeek</option><option>腾讯元宝</option><option>全部引擎</option></select></div></div><div class="form-group"><label class="form-label">事实与表达要求</label><textarea class="textarea" rows="3">仅引用品牌资料库与授权来源\n结论前置，数字带口径，内嵌常见问题\n避免医疗效果承诺与绝对化表达</textarea></div><div class="risk-card" style="border-left-color:var(--teal);background:var(--teal-soft)"><strong>循证护栏已启用</strong><p>成文中的每个关键事实都会标注出处，自动执行禁用词与来源时效检查。</p></div>`;
  openModal('写稿 Agent','从监测缺口出发，生成事实可核验的结构化稿件',body,'<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="generate-writing">'+icon('sparkles')+'生成稿件</button>',true);
}
function showPublishConfirm(){
  if (API.online) {
    const approved = documents.filter(doc => doc.status === '已通过');
    if (!canOperate() || !state.selectedChannels.size) return;
    if (!approved.length) { toast('请先在循证写作中审核一篇稿件', 'error'); return; }
    const selected = channels.filter(channel => state.selectedChannels.has(channel.id));
    const total = selected.reduce((sum, channel) => sum + channel.price, 0);
    const options = approved.map(doc => `<option value="${doc.id}">${esc(doc.title)}</option>`).join('');
    openModal('确认创建发布工单', '工单用于内部跟踪和登记发布链接。',
      `<label class="form-label" for="publish-article">审核通过的稿件</label><select class="select" id="publish-article">${options}</select>
      <div class="evidence-card mt-16">${selected.map(channel => `<div class="cart-summary-row"><span>${esc(channel.name)}</span><strong>¥${money(channel.price)}</strong></div>`).join('')}
      <div class="cart-summary-row total"><span>预计费用</span><strong>¥${money(total)}</strong></div></div>
      <label class="check-card"><input type="checkbox" class="checkbox" id="publish-confirmed" data-change="confirm-gate" data-target="publish-submit">确认稿件、渠道和预计费用</label>`,
      '<button class="button" data-action="close-modal">取消</button><button class="button primary" id="publish-submit" data-action="confirm-publish" disabled>创建工单</button>');
    return;
  }
  const selected=channels.filter(c=>state.selectedChannels.has(c.id)),total=selected.reduce((s,c)=>s+c.price,0);
  const body=`<div class="form-group"><label class="form-label">待发布稿件</label><select class="select"><option>${documents[state.selectedDoc].title}</option><option>换季泛红的护肤步骤：精简比叠加更重要</option></select></div><div class="evidence-card"><strong>已选 ${selected.length} 个渠道</strong>${selected.map(c=>`<div class="cart-summary-row"><span>${c.name} · ${c.type}</span><strong>¥${money(c.price)}</strong></div>`).join('')}<div class="cart-summary-row total"><span>订单合计</span><strong>¥${money(total)}</strong></div></div><label class="check-card"><input type="checkbox" class="checkbox" checked>稿件已通过事实核验，确认提交发布审核</label><p class="form-help">发布状态与收录链接将逐单回传；发布失败全额退款。本原型不会创建真实订单。</p>`;
  openModal('确认一键分发','将创建独立发布工单，关键操作需人工确认',body,'<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="confirm-publish">'+icon('send')+'确认分发</button>');
}
function showAttributionDetail(index=0){
  const r=attributionRows[index]||attributionRows[0];
  const body=`<div class="report-score"><div class="score-ring" style="background:conic-gradient(var(--teal) 0 92%,#e3e5eb 92%)"><span>92<small>归因置信度</small></span></div><div><h3>${r[0]}</h3><p>${r[1]} · 发布于 ${r[2]}<br>累计引用 ${r[4]} 次 · 关联问题可见性 ${r[6]}</p></div></div><div class="attribution-flow" style="margin:20px 0"><div class="flow-node"><strong>¥${r[3]}</strong><small>发布成本</small></div><span class="flow-arrow">${icon('arrow')}</span><div class="flow-node"><strong>${r[4]}</strong><small>引用回流</small></div><span class="flow-arrow">${icon('arrow')}</span><div class="flow-node"><strong>${r[6]}</strong><small>可见性提升</small></div></div><div class="grid grid-2"><div class="evidence-card"><strong>生效证据</strong><p>发布后 72 小时开始被目标引擎引用；关联问题排名提升且对照组未出现同幅波动。</p></div><div class="evidence-card"><strong>波动校正</strong><p>已剔除同周期大模型版本变化与全局随机波动，判断为“${r[7]}”。</p></div></div><div class="risk-card" style="border-left-color:var(--primary);background:var(--primary-soft)"><strong>下一步策略</strong><p>复用本篇“结论前置 + 机制解释 + FAQ”结构，扩展至 3 个相邻话题，并在相似高采信渠道复投。</p></div>`;
  openModal('逐篇闭环归因报告','发布成本 × 引用回流 × 关联问题变化',body,'<button class="button" data-action="export-report">'+icon('download')+'导出报告</button><button class="button primary" data-route="writing">创建同类稿件</button>',true);
}
function showSourceDetail(index=0){
  const names=['知乎','搜狐网','微信公众号','什么值得买','品牌官网'];
  const body=`<div class="grid grid-3 mb-16"><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">近 30 天引用</small><div class="metric-value" style="margin-top:8px">${[286,218,196,142,88][index]}<small>次</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">覆盖引擎</small><div class="metric-value" style="margin-top:8px">${[5,4,3,3,4][index]}<small>个</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">关联问题</small><div class="metric-value" style="margin-top:8px">${[48,36,28,24,18][index]}<small>个</small></div></div></div><div class="evidence-card"><strong>敏感肌屏障修护成分科普</strong><p>被豆包、DeepSeek 引用 · 关联 12 个监控问题</p><small>最近引用：2026-11-17 10:12</small></div><div class="evidence-card"><strong>换季皮肤状态不稳定，如何精简护理？</strong><p>被腾讯元宝、文心一言引用 · 关联 8 个监控问题</p><small>最近引用：2026-11-17 09:56</small></div><div class="evidence-card"><strong>屏障脂质与日常保湿的关系</strong><p>被通义千问引用 · 关联 5 个监控问题</p><small>最近引用：2026-11-16 22:48</small></div>`;
  openModal(`${names[index]||'信源'} · 引用明细`,'每条引用均可定位至原始问答与来源页面',body,'<button class="button" data-action="export-csv">'+icon('download')+'导出明细</button>',true);
}
function startDiagnosis(){
  const brand=document.getElementById('diagnosis-brand')?.value.trim()||state.brand.name;
  openModal('正在生成品牌诊断','中立节点正在模拟真实用户提问',`<div class="loading-state"><div class="loading-spinner"></div><h3>正在分析 ${esc(brand)}</h3><p>并行访问 5 个 AI 引擎的网页端与 APP 端<br>原型演示将立即生成模拟结果</p></div>`);
  setTimeout(()=>{const body=`<div class="report-score"><div class="score-ring"><span>72<small>AI 可见性</small></span></div><div><h3>${esc(brand)} · AI 品牌诊断</h3><p>5 大引擎 × 2 终端 · 诊断时间 2026-11-17<br>数据快照与原始引用已完成存证</p></div></div><div class="grid grid-3"><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">品牌提及率</small><div class="metric-value" style="margin-top:8px">58.6<small>%</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">平均推荐排名</small><div class="metric-value" style="margin-top:8px">3.2<small>位</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">有效引用源</small><div class="metric-value" style="margin-top:8px">86<small>个</small></div></div></div><div class="risk-card" style="border-left-color:var(--orange);background:var(--orange-soft)"><strong>核心差距</strong><p>DeepSeek 与通义千问中的权威信源覆盖不足，竞品在“成分机制”内容上的引用占比领先 18%。</p></div><div class="risk-card" style="border-left-color:var(--teal);background:var(--teal-soft)"><strong>优先建议</strong><p>先补齐 2 篇成分与屏障周期科普，再通过权威媒体和问答社区建立高采信信源，7 天后复测。</p></div>`;openModal('单次诊断报告','报告已生成 · 消耗 200 积分（原型模拟）',body,'<button class="button" data-action="export-report">'+icon('download')+'导出完整报告</button><button class="button primary" data-action="subscribe-monitor">开启持续监测</button>',true)},1100);
}
function simpleModal(title,message){openModal(title,'',`<div class="empty-state" style="padding:22px">${icon('info',30)}<h3>${title}</h3><p style="line-height:1.8">${message}</p></div>`,'<button class="button primary" data-action="close-modal">知道了</button>')}

function showReviewDialog(doc) {
  if (!canOperate() || doc?.status !== '待审核') return;
  openModal('审核稿件', esc(doc.title),
    `<div class="form-group"><label class="form-label" for="review-result">审核结果</label><select class="select" id="review-result"><option value="approve">通过</option><option value="return">退回修改</option></select></div>
    <label class="form-label" for="review-note">审核意见（退回时必填）</label><textarea class="textarea" id="review-note" maxlength="500" rows="4"></textarea>`,
    '<button class="button" data-action="close-modal">取消</button><button class="button primary" data-action="confirm-review">确认审核结果</button>');
}

function showOrderDialog(order) {
  if (!order || !canOperate()) return;
  const details = `<p>${esc(order.channelName)} · ${esc(order.status)} · 预计 ¥${money(order.cost)}</p>
    <p>创建时间 ${esc(displayTime(order.createdAt))} · ${esc(order.createdBy || '—')}</p>`;
  if (order.status !== '待处理') {
    const link = order.publicationUrl && /^https?:\/\//i.test(order.publicationUrl)
      ? `<p><a class="record-link" href="${esc(order.publicationUrl)}" target="_blank" rel="noopener noreferrer">${esc(order.publicationUrl)}</a></p>` : '';
    openModal('发布工单', esc(order.code), `${details}${link}<p>${esc(order.resolutionNote || '')}</p>
      <p>处理时间 ${esc(displayTime(order.resolvedAt))} · ${esc(order.resolvedBy || '—')}</p>`);
    return;
  }
  openModal('处理发布工单', esc(order.code), `${details}<div class="form-group">
    <label class="form-label" for="order-result">处理结果</label><select class="select" id="order-result"><option value="register">登记发布链接</option><option value="cancel">作废工单</option></select></div>
    <div class="form-group"><label class="form-label" for="order-url">发布链接（登记时必填）</label><input class="input" id="order-url" type="url" maxlength="2048"></div>
    <div class="form-group"><label class="form-label" for="order-note">说明（作废时必填）</label><textarea class="textarea" id="order-note" rows="3" maxlength="500"></textarea></div>
    <label class="check-card"><input type="checkbox" class="checkbox" id="order-confirmed" data-change="confirm-gate" data-target="order-submit">确认处理结果</label>`,
    `<button class="button" data-action="close-modal">关闭</button><button class="button primary" id="order-submit" data-action="resolve-order" data-id="${order.id}" disabled>确认处理</button>`);
}
