const API = {
  /* file:// 直接打开即进入离线演示；也可在地址后加 ?demo=1 强制离线，便于用本地服务器预览或答辩兜底 */
  localDemo: location.protocol === 'file:' || new URLSearchParams(location.search).get('demo') === '1', online: false, defenseMode: false, user: null, csrf: null,
  orders: [], questions: [], workspaceRequest: 0, pending: false, brandStats: new Map()
};

async function apiCall(path, options = {}) {
  const method = options.method || 'GET';
  const headers = new Headers(options.headers);
  if (options.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  if (!['GET', 'HEAD'].includes(method) && API.csrf) headers.set(API.csrf.headerName, API.csrf.token);
  const res = await fetch(path, { ...options, headers });
  if (res.status === 204) return null;
  if (res.ok) return res.json();
  const errorBody = await res.json().catch(() => null);
  const fallback = {400: '请检查输入后重试', 401: '请重新登录', 403: '当前账号无此操作权限', 404: '找不到该记录', 409: '记录状态已更新，请刷新后重试'};
  const error = new Error(errorBody?.detail || fallback[res.status] || '服务暂时不可用，请重试');
  error.status = res.status;
  if (res.status === 401 && API.user) apiShowLogin(error.message);
  throw error;
}

function apiBrandId() { return state.brand?.id; }
function canOperate() { return API.localDemo || API.user?.role === 'OPERATOR'; }
function canEdit() { return API.localDemo || API.user?.role === 'EDITOR'; }
function routeAllowed(route) {
  if (API.defenseMode && ['commerce', 'diagnosis', 'workspaces'].includes(route)) return false;
  return canOperate() || ['overview', 'monitoring', 'writing', 'agent'].includes(route);
}

function apiBadge(text, online) {
  const badge = document.querySelector('.freshness');
  badge.innerHTML = `<i style="background:${online ? '#188038' : '#c4c8d2'}"></i> ${esc(text)}`;
}

function apiShowLogin(message = '') {
  API.online = false;
  API.defenseMode = false;
  API.user = null;
  API.csrf = null;
  API.workspaceRequest++;
  API.orders = [];
  API.questions = [];
  state.chat = [];
  state.selectedChannels.clear();
  state.selectedDoc = 0;
  state.citations = { total: 0, domains: [] };
  state.responses = { total: 0, items: [] };
  brands.length = 0;
  documents.length = 0;
  channels.length = 0;
  document.getElementById('view').replaceChildren();
  document.getElementById('app').hidden = true;
  document.getElementById('login-screen').hidden = false;
  document.getElementById('login-message').textContent = message;
  document.getElementById('login-password').value = '';
  closeModal();
}

async function apiBootstrap() {
  if (API.localDemo) {
    document.body.classList.add('offline-preview');
    document.getElementById('app').hidden = false;
    render();
    apiBadge('离线界面演示', false);
    return;
  }
  try {
    const user = await apiCall('/api/session');
    const [data, csrf] = await Promise.all([apiCall('/api/bootstrap'), apiCall('/api/session/csrf')]);
    if (!data.brands.length) {
      apiShowLogin('这个账号尚未分配品牌工作台');
      return;
    }
    API.user = user;
    API.csrf = csrf;
    API.defenseMode = data.defenseMode === true;
    brands.splice(0, brands.length, ...data.brands);
    channels.splice(0, channels.length, ...data.channels.map(channel => ({
      ...channel, rate: channel.publishRate,
      engines: String(channel.engines || '').split(',').filter(Boolean), auth: '演示资源'
    })));
    API.online = true;
    if (!routeAllowed(state.route)) state.route = 'overview';
    if (location.hash !== `#${state.route}`) history.replaceState(null, '', `#${state.route}`);
    await apiOpenBrand(brands[0]);
    const profile = document.querySelector('.user-card');
    profile.querySelector('.user-avatar').textContent = user.displayName.slice(0, 1);
    profile.querySelector('strong').textContent = user.displayName;
    profile.querySelector('small').textContent = user.username;
    // 计费没有接后端，就别在侧栏摆一个像真的余额：离线演示保留数字，在线一律显示未接入
    const usage = document.querySelector('.usage-card');
    usage.querySelector('.usage-title small').textContent = '演示环境';
    usage.querySelector('.usage-value').innerHTML = '<strong>—</strong><span>未接入计费</span>';
    usage.querySelector('.progress-track').hidden = true;
    document.getElementById('login-screen').hidden = true;
    document.getElementById('app').hidden = false;
    apiBadge(API.defenseMode ? '已连接 · 实际采集' : '已连接 · 项目演示环境', true);
  } catch (error) {
    apiShowLogin(error.status === 401 ? '' : '工作台连接失败，请检查后端与数据库后重试。');
  }
}

async function apiLogin(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const button = form.querySelector('button');
  const message = document.getElementById('login-message');
  if (button.disabled) return;
  button.disabled = true;
  message.textContent = '正在登录…';
  try {
    API.csrf = await apiCall('/api/session/csrf');
    await apiCall('/api/session/login', {
      method: 'POST', body: new URLSearchParams(new FormData(form)),
      headers: {'Content-Type': 'application/x-www-form-urlencoded'}
    });
    form.reset();
    await apiBootstrap();
  } catch (error) {
    message.textContent = error.status === 401 ? '账号或密码错误' : '登录失败，请稍后重试';
  } finally {
    button.disabled = false;
  }
}

async function apiOpenBrand(brand) {
  const request = ++API.workspaceRequest;
  const query = `?brandId=${brand.id}`;
  const [articles, questions, data, overview, citationData, responseData] = await Promise.all([
    apiCall(`/api/articles${query}`), apiCall(`/api/questions${query}`),
    canOperate() ? apiCall(`/api/orders${query}`) : null,
    apiCall(`/api/overview${query}`).catch(() => null),
    apiCall(`/api/citations${query}`).catch(() => null),
    apiCall(`/api/responses${query}&limit=100`).catch(() => null)
  ]);
  if (request !== API.workspaceRequest) return;
  state.brand = brand;
  state.chat = [];
  state.selectedDoc = 0;
  state.selectedChannels.clear();
  state.overview = overview;
  API.questions = questions;
  API.orders = data?.orders || [];
  state.citations = citationData || { total: 0, domains: [] };
  state.responses = responseData || { total: 0, items: [] };
  documents.splice(0, documents.length, ...articles.reverse().map(apiDocument));
  closeModal();
  render();
}

/** 新建品牌工作台：后端建 brand + 初始监控问题，并把授权挂到当前账号名下 */
async function apiCreateBrand(button) {
  const value = id => (document.getElementById(id)?.value || '').trim();
  const name = value('new-brand-name');
  if (!name) {
    toast('请填写品牌名称', 'error');
    document.getElementById('new-brand-name')?.focus();
    return;
  }
  const payload = {
    name,
    industry: value('new-brand-industry'),
    aliases: value('new-brand-aliases'),
    questions: value('new-brand-questions').split('\n').map(line => line.trim()).filter(Boolean)
  };
  await apiAction(button, async () => {
    const brand = await apiCall('/api/brands', { method: 'POST', body: JSON.stringify(payload) });
    brands.push(brand);
    closeModal();
    await apiOpenBrand(brand);
    await apiLoadBrandStats();
    navigate('workspaces');
    const extra = payload.questions.length ? `，含 ${payload.questions.length} 条监控问题` : '';
    toast(`品牌工作台「${brand.name}」已创建${extra}`);
  });
}

/** 工作台列表要显示每个品牌的真实指标：逐品牌拉一次 overview，没有采集数据时后端返回 0，不补假数值 */
async function apiLoadBrandStats() {
  if (!API.online || !brands.length) return;
  const list = brands.slice();
  const stats = await Promise.all(list.map(brand =>
    apiCall(`/api/overview?brandId=${brand.id}`).catch(() => null)));
  API.brandStats = new Map(list.map((brand, index) => [brand.id, stats[index]]));
  if (state.route === 'workspaces') render();
}

/** 重新拉取引用与原始回答（采集完成后调用），驱动洞察与归因页 */async function apiRefreshSources(silent) {
  if (!API.online || !state.brand) return;
  const query = `?brandId=${state.brand.id}`;
  try {
    const [citationData, responseData] = await Promise.all([
      apiCall(`/api/citations${query}`), apiCall(`/api/responses${query}&limit=100`)
    ]);
    state.citations = citationData;
    state.responses = responseData;
    render();
    if (!silent) toast('引用与回答数据已刷新');
  } catch (error) {
    if (!silent) toast(error.message, 'error');
  }
}

function apiDocument(article) {
  let body = article.content || '';
  if (article.contentFormat !== 'text') {
    const template = document.createElement('template');
    template.innerHTML = body;
    template.content.querySelectorAll('script, style').forEach(node => node.remove());
    template.content.querySelectorAll('p, h2, h3, li, blockquote, br').forEach(node => node.after('\n'));
    body = template.content.textContent.trim();
  }
  return { ...article, body, time: displayTime(article.updatedAt) };
}

function displayTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.valueOf()) ? value : date.toLocaleString('zh-CN', { hour12: false });
}

async function apiAction(button, action) {
  if (API.pending) return;
  API.pending = true;
  if (button) button.disabled = true;
  try { await action(); }
  catch (error) { toast(error.message, 'error'); }
  finally {
    API.pending = false;
    if (button) button.disabled = false;
  }
}

async function apiCreateArticle(title, agentLogId) {
  const brandId = apiBrandId();
  const article = await apiCall('/api/articles', { method: 'POST', body: JSON.stringify({ brandId, title, agentLogId }) });
  if (apiBrandId() !== brandId) return;
  documents.unshift(apiDocument(article));
  state.selectedDoc = 0;
  state.writingTab = '稿件工作台';
  navigate('writing');
  toast('草稿已创建');
}

function apiReplaceDocument(article) {
  const index = documents.findIndex(doc => doc.id === article.id);
  if (index >= 0) documents[index] = apiDocument(article);
  return article;
}

async function apiSaveArticle(doc) {
  const title = document.getElementById('editor-title').value.trim();
  const content = document.getElementById('editor-content').value.trim();
  return apiReplaceDocument(await apiCall('/api/articles', { method: 'PUT', body: JSON.stringify({ brandId: apiBrandId(), id: doc.id, title, content, updatedAt: doc.updatedAt }) }));
}

async function apiSubmitArticle(doc) {
  if (!document.getElementById('editor-content').value.trim()) throw new Error('请填写稿件正文');
  const saved = await apiSaveArticle(doc);
  try {
    const article = await apiCall(`/api/articles/${saved.id}/submit`, { method: 'POST', body: JSON.stringify({ brandId: apiBrandId(), updatedAt: saved.updatedAt }) });
    apiReplaceDocument(article);
    toast('稿件已提交审核');
  } finally {
    render();
  }
}

async function apiReviewArticle(doc, approved, note) {
  const article = await apiCall(`/api/articles/${doc.id}/review`, { method: 'POST', body: JSON.stringify({ brandId: apiBrandId(), approved, note, updatedAt: doc.updatedAt }) });
  apiReplaceDocument(article);
  closeModal();
  render();
  toast(approved ? '审核已通过' : '稿件已退回编辑');
}

async function apiSaveQuestions(texts) {
  const brandId = apiBrandId();
  const data = await apiCall('/api/questions', { method: 'PUT', body: JSON.stringify({ brandId, texts }) });
  API.questions = await apiCall(`/api/questions?brandId=${brandId}`);
  closeModal();
  render();
  toast(`已保存 ${data.saved} 条问题`);
}

async function apiPublish(articleId, channelIds, confirmed) {
  const brandId = apiBrandId();
  const data = await apiCall('/api/orders', { method: 'POST', body: JSON.stringify({ brandId, articleId, channelIds, confirmed }) });
  API.orders.unshift(...data.orders.slice().reverse());
  state.selectedChannels.clear();
  state.distributionTab = '发布工单';
  closeModal();
  render();
  toast(`已创建 ${data.created} 个工单，预计合计 ¥${money(data.totalCost)}`);
}

async function apiResolveOrder(order, registered, url, note, confirmed) {
  const updated = await apiCall(`/api/orders/${order.id}/resolve`, { method: 'POST', body: JSON.stringify({ brandId: apiBrandId(), registered, url, note, confirmed }) });
  API.orders = API.orders.map(item => item.id === updated.id ? updated : item);
  closeModal();
  render();
  toast(registered ? '已登记发布链接' : '工单已作废');
}

function apiTextToHtml(text) {
  return String(text || '').split(/\n+/).filter(line => line.trim()).map(line => `<p>${esc(line)}</p>`).join('');
}

/** 重新拉取总览指标（真实聚合结果） */
async function apiRefreshOverview(silent) {
  if (!API.online || !state.brand) return;
  try {
    state.overview = await apiCall(`/api/overview?brandId=${state.brand.id}`);
    render();
    if (!silent) toast('指标已刷新');
  } catch (error) {
    if (!silent) toast(error.message, 'error');
  }
}

/** 触发一次真实采集：调用已配置 API Key 的引擎，落库原始回答 */
async function apiRunCollect(questionId) {
  if (!state.brand) return;
  const brandId = apiBrandId();
  try {
    const engines = await apiCall('/api/engines');
    const ready = engines.filter(engine => engine.configured);
    if (!ready.length) {
      toast('还没有可用引擎，先在面板里填入密钥', 'error');
      apiOpenEngineKeys();
      return;
    }
    toast(`正在调用 ${ready.map(engine => engine.name).join('、')} 采集真实回答，请稍候…`);
    const report = await apiCall('/api/collect', {
      method: 'POST',
      body: JSON.stringify({ brandId, limit: 3, questionIds: questionId ? [questionId] : undefined })
    });
    if (apiBrandId() !== brandId) return;
    const query = `?brandId=${brandId}`;
    const [questions, overview, citationData, responseData] = await Promise.all([
      apiCall(`/api/questions${query}`), apiCall(`/api/overview${query}`),
      apiCall(`/api/citations${query}`), apiCall(`/api/responses${query}&limit=100`)
    ]);
    if (apiBrandId() !== brandId) return;
    API.questions = questions;
    state.overview = overview;
    state.citations = citationData;
    state.responses = responseData;
    render();
    const failed = report.failed ? `，${report.failed} 条失败` : '';
    toast(`采集完成：成功 ${report.success} 条${failed}`, report.success ? 'success' : 'error');
  } catch (error) {
    toast(error.message, 'error');
  }
}

async function showCollectedResponses(questionId) {
  const brandId = apiBrandId();
  const result = await apiCall(`/api/responses?brandId=${brandId}&questionId=${questionId}&limit=10`);
  if (apiBrandId() !== brandId) return;
  const rows = result.items.map(item => `<details class="evidence-card">
    <summary>#${item.id} · ${esc(item.engine)} · ${esc(item.model)} · ${esc(displayTime(item.collectedAt))}</summary>
    ${item.error ? `<p>${esc(item.error)}</p>` : apiTextToHtml(item.answer)}
    ${item.citations.length ? `<p>记录到 ${item.citations.length} 个引用链接</p>${item.citations.map(ref => `<p>${esc(ref.url)}</p>`).join('')}` : ''}
    </details>`);
  openModal('监控问题原始回答', '', rows.join('') || '<p>当前问题暂无采集记录。</p>',
    '<button class="button" data-action="close-modal">关闭</button>', true);
}

/** 引擎密钥面板：密码框录入，保存即清空，接口只回掩码 */
async function apiOpenEngineKeys() {
  let engines = [];
  try {
    engines = await apiCall('/api/engines');
  } catch (error) {
    toast(error.message, 'error');
    return;
  }
  const rows = engines.map(engine => {
    const status = engine.configured
      ? `<span class="status-pill success">已接入 ${esc(engine.masked || '')}</span>`
      : '<span class="status-pill neutral">未配置</span>';
    const source = engine.keySource === 'local' ? '本机密钥文件' : engine.keySource === 'config' ? '环境变量' : '—';
    return `<div style="padding:14px 0;border-bottom:1px solid #eceef5">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:12px">
        <div><strong>${esc(engine.name)}</strong><small class="form-help" style="display:block">${esc(engine.model || '未指定模型')} · ${engine.search ? '支持联网检索，可返回引用源' : '不返回引用源'} · 来源 ${source}</small></div>
        <div>${status}</div>
      </div>
      <div style="display:flex;gap:8px;align-items:center;margin-top:10px">
        <input class="input" type="password" data-engine-key="${esc(engine.id)}" placeholder="${engine.configured ? '替换为新密钥' : '粘贴 API Key'}" autocomplete="new-password" spellcheck="false" style="flex:1">
        <button class="button small primary" data-action="save-engine-key" data-engine="${esc(engine.id)}">保存</button>
        ${engine.configured ? `<button class="button small" data-action="verify-engine" data-engine="${esc(engine.id)}">测试连通</button>` : ''}
        ${engine.keySource === 'local' ? `<button class="button small" data-action="clear-engine-key" data-engine="${esc(engine.id)}">清除</button>` : ''}
      </div>
    </div>`;
  }).join('');
  openModal('引擎接入配置',
    '密钥只写入本机文件：不入库、不进仓库、不进日志。保存后输入框立即清空，接口只回传掩码。',
    `${rows}<p class="form-help" style="margin-top:14px">DeepSeek 的 API 不返回引用源，所以引用源构成会为空；换用通义千问并开启 enable_search 后，search_info 会自动落库为引用源。</p>`,
    '<button class="button" data-action="close-modal">关闭</button>', true);
}

async function apiSaveEngineKey(id) {
  const input = document.querySelector(`[data-engine-key="${id}"]`);
  const value = input ? input.value.trim() : '';
  // 先清空输入框，明文不留在 DOM 里
  if (input) input.value = '';
  if (!value) { toast('请先粘贴密钥', 'error'); return; }
  if (value.length < 16) { toast('密钥长度不对，请确认复制完整', 'error'); return; }
  try {
    const saved = await apiCall(`/api/engines/${id}/key`, {
      method: 'POST', body: JSON.stringify({ apiKey: value })
    });
    toast(`已保存，掩码 ${saved.masked}`, 'success');
    await apiOpenEngineKeys();
    if (state.brand) await apiRefreshOverview(true);
  } catch (error) {
    toast(error.message, 'error');
  }
}

async function apiVerifyEngine(id) {
  try {
    toast('正在用当前密钥发一次最小请求…');
    const result = await apiCall(`/api/engines/${id}/verify`, { method: 'POST' });
    if (result.ok) toast(`连通正常：${result.latencyMs}ms，模型回复「${result.reply || ''}」`, 'success');
    else toast(`连通失败：${result.error || '未知错误'}`, 'error');
  } catch (error) {
    toast(error.message, 'error');
  }
}

async function apiClearEngineKey(id) {
  try {
    await apiCall(`/api/engines/${id}/key`, { method: 'DELETE' });
    toast('已清除本机保存的密钥');
    await apiOpenEngineKeys();
  } catch (error) {
    toast(error.message, 'error');
  }
}

document.getElementById('login-form').addEventListener('submit', apiLogin);
apiBootstrap();
