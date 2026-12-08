const channels=[
  {id:0,name:'知乎',type:'问答社区',citations:286,rate:'92%',price:680,engines:['豆包','DS','千问'],recommended:true,auth:'机构认证'},
  {id:1,name:'搜狐网',type:'综合门户',citations:218,rate:'96%',price:460,engines:['豆包','DS','文心'],recommended:true,auth:'媒体认证'},
  {id:2,name:'新华网客户端',type:'官方网媒',citations:186,rate:'98%',price:1280,engines:['DS','元宝','文心'],recommended:true,auth:'官方媒体'},
  {id:3,name:'微信公众号精选',type:'自媒体',citations:196,rate:'88%',price:360,engines:['元宝','DS'],recommended:false,auth:'账号认证'},
  {id:4,name:'什么值得买',type:'垂直媒体',citations:142,rate:'90%',price:580,engines:['千问','豆包'],recommended:true,auth:'媒体认证'},
  {id:5,name:'地方生活门户',type:'地方门户',citations:74,rate:'82%',price:220,engines:['文心','豆包'],recommended:false,auth:'媒体认证'}
];
function cartTemplate(){
  const selected=channels.filter(c=>state.selectedChannels.has(c.id)),total=selected.reduce((s,c)=>s+c.price,0);
  return `<div class="card-header"><div><h3 class="card-title">已选渠道 <span class="cart-count">${selected.length}</span></h3><p class="card-subtitle">按渠道列出预计费用</p></div>${selected.length?'<button class="card-link" data-action="clear-cart">清空</button>':''}</div><div class="card-body">${selected.length?selected.map(c=>`<div class="cart-item"><span>${c.name}</span><strong>¥${money(c.price)}</strong><button data-action="remove-channel" data-id="${c.id}" aria-label="移除">${icon('close')}</button></div>`).join(''):`<div class="cart-empty">${icon('cart')}<p>勾选左侧渠道<br>或使用智能渠道组合</p></div>`}<div class="cart-summary"><div class="cart-summary-row"><span>内容发布</span><span>${selected.length} 个工单</span></div><div class="cart-summary-row"><span>发布结果</span><span>人工登记</span></div><div class="cart-summary-row total"><span>合计</span><strong>¥${money(total)}</strong></div><button class="button primary" data-action="publish" ${selected.length?'':'disabled'}>${icon('send')}核对并创建工单</button><p class="form-help" style="text-align:center">工单用于内部跟踪</p></div></div>`;
}
function channelResources(){
  const rows=channels.map(c=>`<tr data-search-row="${c.name} ${c.type}" data-channel-type="${c.type}"><td><input class="checkbox" type="checkbox" data-change="channel" data-id="${c.id}" ${state.selectedChannels.has(c.id)?'checked':''}></td><td><div class="channel-name"><span class="channel-logo">${c.name[0]}</span><div><span class="table-title">${c.name}</span>${c.recommended?'<span class="recommend-tag">智能推荐</span>':''}<small class="table-sub">${c.auth}</small></div></div></td><td>${c.type}</td><td><strong>${c.citations}</strong><small class="table-sub">近 30 天</small></td><td><span class="positive">${c.rate}</span></td><td><div class="engine-pref">${c.engines.map(e=>`<span class="engine-chip">${e}</span>`).join('')}</div></td><td><strong>¥${money(c.price)}</strong><small class="table-sub">/ 篇</small></td><td><button class="table-action" data-action="channel-detail" data-id="${c.id}">详情</button></td></tr>`).join('');
  return `<div class="channel-layout"><article class="card channel-table"><div class="card-body"><div class="toolbar"><div class="search-input"><span>${icon('search')}</span><input class="input" placeholder="搜索渠道" data-action="row-search"></div><select class="select" data-change="channel-type"><option>全部类型</option>${['问答社区','综合门户','官方网媒','自媒体','垂直媒体','地方门户'].map(t=>`<option ${state.channelType===t?'selected':''}>${t}</option>`).join('')}</select><button class="button small" data-action="smart-plan">${icon('sparkles')}智能组合</button><span class="form-help">全平台公共资源，不随品牌切换</span></div><div class="table-wrap"><table><thead><tr><th></th><th>渠道</th><th>类型</th><th>AI 引用</th><th>出稿率</th><th>收录引擎</th><th>价格</th><th></th></tr></thead><tbody>${rows}</tbody></table></div></div></article><aside class="card selection-cart" id="cart-container">${cartTemplate()}</aside></div>`;
}
function workOrders(){
  if (API.online) return workspaceOrders();
  const orders=[['ORD-20261117-008','敏感肌屏障修护需要多久？','知乎 · 搜狐网 · 新华网','¥2,420','审核中','预计 11-18'],['ORD-20261116-012','神经酰胺与屏障脂质科普','什么值得买','¥580','已发布','查看链接'],['ORD-20261115-006','学生党如何选择温和修护精华？','微信公众号精选','¥360','已收录','查看链接'],['ORD-20261114-003','换季泛红护理步骤','地方生活门户','¥220','发布失败','已退款']];
  return `<article class="card"><div class="card-body"><div class="toolbar"><div class="search-input"><span>${icon('search')}</span><input class="input" placeholder="搜索工单或稿件" data-action="row-search"></div><select class="select"><option>全部状态</option><option>审核中</option><option>已发布</option><option>已收录</option></select><div class="spacer"></div><button class="button small" data-action="export-report">${icon('download')}导出账单</button></div><div class="table-wrap"><table><thead><tr><th>工单编号 / 稿件</th><th>投放渠道</th><th>费用</th><th>状态</th><th>收录 / 出稿</th><th>操作</th></tr></thead><tbody>${orders.map(o=>`<tr data-search-row="${o[0]} ${o[1]}"><td><span class="table-title">${o[1]}</span><small class="table-sub mono">${o[0]}</small></td><td>${o[2]}</td><td><strong>${o[3]}</strong></td><td><span class="status-pill ${o[4]==='已发布'||o[4]==='已收录'?'success':o[4]==='发布失败'?'danger':'warning'}"><i></i>${o[4]}</span></td><td>${o[5]}</td><td><button class="table-action" data-action="order-detail">工单详情</button></td></tr>`).join('')}</tbody></table></div></div></article>`;
}
function creators(){
  const list=[['林博士说护肤','抖音','128.6w','36','4.2%','成分机制 · 功效测评'],['配方师小秦','B 站','68.2w','28','5.1%','配方解析 · 成分科普'],['梨子的护肤笔记','小红书','42.8w','31','6.8%','敏感肌 · 真实测评'],['安安科学护肤','视频号','35.4w','19','3.7%','屏障护理 · 日常科普'],['成分党观察室','B 站','92.1w','24','4.5%','成分分析 · 横评'],['一颗桃桃','小红书','28.6w','17','7.2%','换季护理 · 好物分享']];
  return `<div class="creator-grid">${list.map((c,i)=>`<article class="card creator-card"><div class="creator-head"><span class="creator-avatar">${c[0][0]}</span><div><h3>${c[0]}</h3><p>${c[1]} · ${c[5]}</p></div></div><div class="creator-stats"><div><strong>${c[2]}</strong><small>粉丝量</small></div><div><strong>${c[3]}</strong><small>AI 引用</small></div><div><strong>${c[4]}</strong><small>互动率</small></div></div><button class="button small ${i<2?'primary':'soft'}" style="width:100%" data-action="creator-contact" data-name="${c[0]}">${i<2?'推荐合作':'查看合作详情'}</button></article>`).join('')}</div>`;
}
function mediaPlan(){
  const plans=[['权威背书层','官方网媒 · 综合门户','40%','¥5,120','#1a73e8'],['专业解释层','问答社区 · 垂直媒体','35%','¥4,480','#188038'],['真实口碑层','自媒体 · 达人内容','20%','¥2,560','#f9ab00'],['自有沉淀层','品牌官网 · 官方账号','5%','¥640','#1a73e8']];
  return `<div class="main-grid equal-grid"><article class="card"><div class="card-header"><div><h3 class="card-title">建议媒体组合</h3><p class="card-subtitle">基于各引擎取材偏好与本期 ¥12,800 预算</p></div><button class="button small primary" data-action="smart-plan">应用到渠道选择</button></div><div class="card-body"><div class="budget-list">${plans.map(p=>`<div><div class="budget-row-head"><span>${p[0]} · ${p[1]}</span><strong>${p[3]} / ${p[2]}</strong></div><div class="progress-track"><i style="width:${p[2]};background:${p[4]}"></i></div></div>`).join('')}</div><div class="risk-card" style="border-left-color:var(--primary);background:var(--primary-soft)"><strong>发布节奏建议</strong><p>第 1 周完成权威媒体与专业问答铺设，第 2 周补充真实口碑内容，第 3 周追踪引用回流并复测核心问题。</p></div></div></article><article class="card"><div class="card-header"><div><h3 class="card-title">预期效果与口径</h3><p class="card-subtitle">基于历史渠道表现估算，不构成效果承诺</p></div></div><div class="card-body"><div class="grid grid-2"><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">预计新增引用</small><div class="metric-value" style="margin-top:10px">120–160<small>次</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">预计出稿周期</small><div class="metric-value" style="margin-top:10px">3–7<small>天</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">覆盖 AI 引擎</small><div class="metric-value" style="margin-top:10px">5<small>个</small></div></div><div class="metric-card" style="background:var(--surface-soft)"><small class="muted">追踪周期</small><div class="metric-value" style="margin-top:10px">30<small>天</small></div></div></div></div></article></div>`;
}
function renderDistribution(){
  if (API.defenseMode && !channels.length) {
    return `${pageHeading('精准发稿', '渠道登记与发布工单。')}
      ${tabs(['渠道资源', '发布工单'], state.distributionTab, 'distribution-tab')}
      ${state.distributionTab === '发布工单' ? workspaceOrders() : '<article class="card empty-state"><h2>暂无已核验渠道</h2><p>录入已授权渠道及报价后可创建工单。</p></article>'}`;
  }
  const actions=`<button class="button" data-route="attribution">${icon('attribution')}查看投放归因</button><button class="button primary" data-action="smart-plan">${icon('sparkles')}生成媒体方案</button>`;
  let content=state.distributionTab==='发布工单'?workOrders():state.distributionTab==='达人资源'?creators():state.distributionTab==='媒体规划'?mediaPlan():channelResources();
  return `${pageHeading('精准发稿','选择渠道、创建内部工单，登记发布链接或作废待处理工单。',actions)}${tabs(API.online ? ['渠道资源','发布工单'] : ['渠道资源','发布工单','达人资源','媒体规划'],state.distributionTab,'distribution-tab')}${content}`;
}

function workspaceOrders() {
  const rows = API.orders.map(order => {
    const tone = order.status === '已登记发布' ? 'success' : order.status === '已作废' ? 'danger' : 'warning';
    return `<tr data-search-row="${esc(`${order.code} ${order.articleTitle} ${order.channelName}`)}">
      <td><strong class="table-title">${esc(order.articleTitle)}</strong><small class="table-sub mono">${esc(order.code)}</small></td>
      <td>${esc(order.channelName)}</td><td>¥${money(order.cost)}</td>
      <td><span class="status-pill ${tone}">${esc(order.status)}</span></td>
      <td>${esc(displayTime(order.createdAt))}</td>
      <td><button class="table-action" data-action="order-detail" data-id="${order.id}">${order.status === '待处理' ? '处理' : '详情'}</button></td></tr>`;
  }).join('');
  const total = API.orders.filter(order => order.status !== '已作废').reduce((sum, order) => sum + order.cost, 0);
  return `<article class="card"><div class="card-body">
    <div class="toolbar"><div class="search-input"><input class="input" aria-label="按编号、稿件或渠道搜索" placeholder="搜索工单、稿件或渠道" data-action="row-search"></div><div class="spacer"></div><span class="form-help">有效工单预计费用 ¥${money(total)}</span></div>
    ${rows ? `<div class="table-wrap"><table><thead><tr><th>稿件 / 工单编号</th><th>渠道</th><th>预计费用</th><th>状态</th><th>创建时间</th><th>操作</th></tr></thead><tbody>${rows}</tbody></table></div>` : '<div class="empty-state">当前品牌暂无发布工单。</div>'}
  </div></article>`;
}
