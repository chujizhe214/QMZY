const agentPrompts = [
  ['attribution', '汇总当前品牌的监测概览'],
  ['insight', '诊断排名下降最明显的问题'],
  ['layers', '按样例引用量推荐渠道并计算预算'],
  ['edit', '生成一篇解释当前监测结果的循证初稿'],
  ['file', '列出当前品牌待审核稿件']
];

function renderAgentAnswer(answer) {
  const evidence = answer.evidence.map(item => `<li><strong>${esc(item.source)} #${item.id} · ${esc(item.title)}</strong><p>${esc(item.excerpt)}</p></li>`).join('');
  return `<div class="agent-result"><span class="status-pill ${answer.outcome === '已回答' ? 'success' : 'warning'}">${esc(answer.outcome)}</span>
    <div>${apiTextToHtml(answer.reply)}</div>
    ${evidence ? `<details><summary>查看 ${answer.evidence.length} 项回答依据</summary><ul>${evidence}</ul></details>` : ''}
    <p class="form-help">对话 #${answer.id} · ${esc(answer.task)} · ${esc(displayTime(answer.createdAt))}</p></div>`;
}

function renderAgent() {
  const history = API.online ? '<button class="button" data-action="agent-history">对话记录</button>' : '';
  const input = API.online ? `<div class="chat-input-area"><div class="chat-input-box">
    <textarea id="agent-input" maxlength="1000" placeholder="输入一个当前品牌的任务" aria-label="给 Agent 发送任务"></textarea>
    <div class="chat-input-tools"><button class="chat-send" data-action="agent-send" aria-label="发送">${icon('send',14)}</button></div></div></div>` : '';
  const messages = state.chat?.length ? state.chat.map(message => message.role === 'user'
    ? `<div class="chat-message user"><div class="message-bubble">${esc(message.text)}</div></div>`
    : `<div class="chat-message"><span class="agent-avatar">${icon('agent',16)}</span><div class="message-bubble">${message.answer ? renderAgentAnswer(message.answer) : esc(message.text)}</div></div>`).join('')
    : `<div class="chat-welcome"><span class="agent-avatar">${icon('agent',23)}</span><h2>${esc(state.brand.name)}的任务助手</h2><p>${API.online ? '选择一个任务，或用自己的话提问。' : '从后端打开工作台并登录后即可查询。'}</p></div>`;
  return `${pageHeading('GEO Agent', '查询当前品牌的样本、知识条目和待审核稿件。审核与发稿由对应角色在工作台确认。', history)}
    <div class="agent-layout"><section class="card agent-chat"><div class="agent-header"><span class="agent-avatar">${icon('agent',18)}</span><div><strong>GEO 优化智能体</strong><small>${esc(state.brand.name)}</small></div></div>
    <div class="chat-scroll" id="chat-scroll" aria-live="polite">${messages}</div>${input}</section>
    <aside class="card task-panel"><div class="task-panel-section"><h3>可处理的任务</h3><div class="agent-prompt-list">
    ${agentPrompts.map(([glyph, prompt]) => `<button class="prompt-card" data-action="agent-prompt" data-prompt="${esc(prompt)}" ${API.online ? '' : 'disabled'}>${icon(glyph)}${esc(prompt)}</button>`).join('')}
    </div></div><div class="task-panel-section"><h3>数据范围</h3><p class="form-help">使用工作台数据库中的演示监测结果和知识条目。缺少时间序列、原始信源或授权资料时，会指出缺少的依据。</p></div></aside></div>`;
}

function showAgentHistory(records) {
  const body = records.length ? records.map(item => `<details class="evidence-card"><summary>${esc(item.prompt)} · ${esc(displayTime(item.createdAt))}</summary>${renderAgentAnswer(item)}</details>`).join('') : '<p>当前品牌暂无对话记录。</p>';
  openModal('对话记录', '当前账号在此品牌最近的 20 次对话', body,
    '<button class="button" data-action="close-modal">关闭</button>', true);
}
