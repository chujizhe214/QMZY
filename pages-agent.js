const agentPrompts = [
  ['attribution', '汇总当前品牌的监测概览'],
  ['insight', '诊断排名下降最明显的问题'],
  ['layers', '按样例引用量推荐渠道并计算预算'],
  ['edit', '生成一篇解释当前监测结果的循证初稿'],
  ['file', '列出当前品牌待审核稿件']
];

const agentAdditionalPrompts = [
  ['insight', '根据当前监测生成优化计划和循证初稿'],
  ['activity', '列出还没采集到回答的问题'],
  ['layers', '列出当前品牌的引用信源'],
  ['file', 'TOP3 推荐率怎么算？']
];

const defenseAgentPrompts = [
  ['attribution', '汇总当前品牌的监测概览'],
  ['activity', '列出还没采集到回答的问题'],
  ['file', 'DeepSeek API 接入支持 OpenAI 兼容吗？'],
  ['edit', '根据当前监测生成优化计划和循证初稿'],
  ['file', '列出当前品牌待审核稿件']
];

function agentEvidenceLink(item) {
  return /^https:\/\//i.test(item.url || '')
    ? `<a href="${esc(item.url)}" target="_blank" rel="noopener noreferrer">查看来源</a>`
    : '';
}

function renderAgentEvidence(items) {
  return `<ul>${items.map(item => `<li><strong>${esc(item.source)} #${item.id} · ${esc(item.title)}</strong><p>${esc(item.excerpt)}</p>${agentEvidenceLink(item)}</li>`).join('')}</ul>`;
}

function renderAgentAnswer(answer) {
  const canUseDraft = canEdit() && answer.outcome === '已回答' && answer.task === '优化计划' &&
    answer.reply.includes('\n\n循证初稿\n标题｜');
  return `<div class="agent-result"><span class="status-pill ${answer.outcome === '已回答' ? 'success' : 'warning'}">${esc(answer.outcome)}</span>
    <div>${apiTextToHtml(answer.reply)}</div>
    ${answer.evidence.length ? `<details><summary>查看 ${answer.evidence.length} 项回答依据</summary>${renderAgentEvidence(answer.evidence)}</details>` : ''}
    ${canUseDraft ? `<button class="button agent-knowledge-prompt" data-action="agent-use-draft" data-id="${answer.id}">保存为草稿</button>` : ''}
    <p class="form-help">对话 #${answer.id} · ${esc(answer.task)} · ${esc(displayTime(answer.createdAt))}</p></div>`;
}

function renderAgent() {
  const prompts = API.defenseMode
    ? defenseAgentPrompts.map(([glyph, prompt]) => [glyph, /DeepSeek API/.test(prompt) && state.brand.name !== 'DeepSeek' ? 'TOP3 推荐率怎么算？' : prompt])
    : [...agentPrompts, ...agentAdditionalPrompts];
  const actions = API.online ? `<button class="button" data-action="agent-knowledge">品牌知识库</button>
    <button class="button" data-action="agent-history">对话记录</button>` : '';
  const input = API.online ? `<div class="chat-input-area"><div class="chat-input-box">
    <textarea id="agent-input" maxlength="1000" placeholder="例如，TOP3 推荐率怎么算？" aria-label="给 Agent 发送任务"></textarea>
    <div class="chat-input-tools"><button class="chat-send" data-action="agent-send" aria-label="发送">${icon('send',14)}</button></div></div></div>` : '';
  const messages = state.chat?.length ? state.chat.map(message => message.role === 'user'
    ? `<div class="chat-message user"><div class="message-bubble">${esc(message.text)}</div></div>`
    : `<div class="chat-message"><span class="agent-avatar">${icon('agent',16)}</span><div class="message-bubble">${message.answer ? renderAgentAnswer(message.answer) : esc(message.text)}</div></div>`).join('')
    : `<div class="chat-welcome"><span class="agent-avatar">${icon('agent',23)}</span><h2>${esc(state.brand.name)}的任务助手</h2><p>${API.online ? '选择一个任务，或用自己的话提问。' : '从后端打开工作台并登录后即可查询。'}</p></div>`;
  return `${pageHeading('GEO Agent', '查询品牌监测与知识条目，生成带依据的优化计划和初稿。', actions)}
    <div class="agent-layout"><section class="card agent-chat"><div class="agent-header"><span class="agent-avatar">${icon('agent',18)}</span><div><strong>GEO 优化智能体</strong><small>${esc(state.brand.name)}</small></div></div>
    <div class="chat-scroll" id="chat-scroll" aria-live="polite">${messages}</div>${input}</section>
    <aside class="card task-panel"><div class="task-panel-section"><h3>可处理的任务</h3><div class="agent-prompt-list">
    ${prompts.map(([glyph, prompt]) => `<button class="prompt-card" data-action="agent-prompt" data-prompt="${esc(prompt)}" ${API.online ? '' : 'disabled'}>${icon(glyph)}${esc(prompt)}</button>`).join('')}
    </div></div></aside></div>`;
}

function showAgentKnowledge(entries) {
  const body = entries.length ? entries.map(entry => `<article class="evidence-card">
    <h3>${esc(entry.title)}</h3>
    <div>${apiTextToHtml(entry.excerpt)}${agentEvidenceLink(entry)}</div>
    <button class="button agent-knowledge-prompt" data-action="agent-prompt" data-prompt="${esc(entry.title)}">向智能体提问</button>
    </article>`).join('') : '<p>当前品牌暂无知识条目。</p>';
  openModal('品牌知识库', '', body, '<button class="button" data-action="close-modal">关闭</button>', true);
}

function showAgentHistory(records) {
  const body = records.length ? records.map(item => `<details class="evidence-card"><summary>${esc(item.prompt)} · ${esc(displayTime(item.createdAt))}</summary>${renderAgentAnswer(item)}</details>`).join('') : '<p>当前品牌暂无对话记录。</p>';
  openModal('对话记录', '当前账号在此品牌最近的 20 次对话', body,
    '<button class="button" data-action="close-modal">关闭</button>', true);
}
