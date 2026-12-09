import { reactive } from 'vue'
import { API, apiCall } from './api'
import { closeModal, toast } from './ui'
import * as fixtures from './fixtures'
import { displayTime, htmlToText } from './lib/format'

const emptyCitations = () => ({ total: 0, domains: [] })
const emptyResponses = () => ({ total: 0, items: [] })

export const state = reactive({
  ready: false,
  online: false,
  demo: false,
  defenseMode: false,
  user: null,
  loginMessage: '',
  brands: [],
  brand: null,
  channels: [],
  documents: [],
  questions: [],
  orders: [],
  overview: null,
  credits: null,
  citations: emptyCitations(),
  responses: emptyResponses(),
  date: '近 30 天',
  terminal: '全部终端',
  monitorTab: '排名监测',
  writingTab: '稿件工作台',
  distributionTab: '渠道资源',
  channelType: '全部类型',
  selectedChannels: [],
  addedTopics: [],
  selectedDoc: 0,
  verified: false,
  chat: [],
  brandStats: {},
  statsLoading: false,
  pending: false,
  workspaceRequest: 0,
  searchQuery: ''
})

export const canOperate = () => state.demo || state.user?.role === 'OPERATOR'
export const canEdit = () => state.demo || state.user?.role === 'EDITOR'

const EDITOR_ROUTES = ['overview', 'monitoring', 'writing', 'agent']
export function routeAllowed(route) {
  if (state.defenseMode && ['commerce', 'diagnosis', 'workspaces'].includes(route)) return false
  return canOperate() || EDITOR_ROUTES.includes(route)
}

export function currentBrandId() {
  return state.brand?.id
}

function normalizeChannels(list) {
  return (list || []).map(channel => ({
    ...channel,
    rate: channel.publishRate,
    engines: Array.isArray(channel.engines)
      ? channel.engines
      : String(channel.engines || '').split(',').filter(Boolean),
    auth: channel.auth || '演示资源'
  }))
}

function toDocument(article) {
  const body = article.contentFormat !== 'text' ? htmlToText(article.content || '') : (article.content || '')
  return { ...article, body, time: article.updatedAt ? displayTime(article.updatedAt) : '—' }
}

const daysOf = range => (range === '近 7 天' ? 7 : range === '近 90 天' ? 90 : 30)

/* ---------------- 演示模式 ---------------- */

export function loadDemo() {
  state.demo = true
  state.online = false
  state.ready = true
  state.user = { displayName: '林晓', username: 'demo', role: 'OPERATOR' }
  state.brands = fixtures.demoBrands.slice()
  state.brand = state.brands[0]
  state.channels = normalizeChannels(fixtures.demoChannels)
  state.overview = fixtures.buildDemoOverview(state.brand)
  state.brandStats = Object.fromEntries(state.brands.map(brand => [brand.id, fixtures.buildDemoOverview(brand)]))
  state.questions = structuredClone(fixtures.demoQuestions)
  state.documents = structuredClone(fixtures.demoDocuments)
  state.orders = structuredClone(fixtures.demoOrders)
  state.citations = structuredClone(fixtures.demoCitations)
  state.responses = structuredClone(fixtures.demoResponses)
  state.selectedDoc = 0
  state.selectedChannels = []
  state.chat = []
}

function reset() {
  state.online = false
  state.demo = false
  state.defenseMode = false
  state.user = null
  state.brands = []
  state.brand = null
  state.channels = []
  state.documents = []
  state.questions = []
  state.orders = []
  state.overview = null
  state.citations = emptyCitations()
  state.responses = emptyResponses()
  state.chat = []
  state.selectedChannels = []
  state.selectedDoc = 0
  state.brandStats = {}
  state.workspaceRequest++
  closeModal()
}

/* ---------------- 登录 / 启动 ---------------- */

export async function bootstrap() {
  if (API.localDemo) {
    loadDemo()
    return
  }
  try {
    const user = await apiCall('/api/session')
    const [data, csrf] = await Promise.all([apiCall('/api/bootstrap'), apiCall('/api/session/csrf')])
    if (!data.brands.length) {
      state.ready = true
      state.online = false
      state.loginMessage = '这个账号尚未分配品牌工作台'
      return
    }
    API.csrf = csrf
    state.user = user
    state.online = true
    state.defenseMode = data.defenseMode === true
    state.brands = data.brands
    state.channels = normalizeChannels(data.channels)
    state.ready = true
    await loadCredits()
    await openBrand(state.brands[0])
  } catch (error) {
    state.ready = true
    state.online = false
    state.loginMessage = error.status === 401 ? '' : '工作台连接失败，请检查后端与数据库后重试。'
  }
}

export async function login(username, password) {
  API.csrf = await apiCall('/api/session/csrf')
  await apiCall('/api/session/login', {
    method: 'POST',
    body: new URLSearchParams({ username, password }),
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
  })
  await bootstrap()
}

export async function logout() {
  try {
    await apiCall('/api/session/logout', { method: 'POST' })
  } catch {
    /* 会话已失效时无需阻断退出 */
  }
  reset()
  state.ready = true
  state.loginMessage = '已退出登录'
}

API.onUnauthorized = message => {
  reset()
  state.ready = true
  state.loginMessage = message || ''
}

/* ---------------- 品牌工作台 ---------------- */

export async function openBrand(brand) {
  if (!brand) return
  if (state.demo) {
    state.brand = brand
    state.overview = state.brandStats[brand.id] || fixtures.buildDemoOverview(brand)
    state.chat = []
    state.selectedDoc = 0
    state.selectedChannels = []
    closeModal()
    return
  }
  const request = ++state.workspaceRequest
  const query = `?brandId=${brand.id}`
  const [articles, questions, orderData, overview, citationData, responseData] = await Promise.all([
    apiCall(`/api/articles${query}`),
    apiCall(`/api/questions${query}`),
    canOperate() ? apiCall(`/api/orders${query}`) : null,
    apiCall(`/api/overview${query}`).catch(() => null),
    apiCall(`/api/citations${query}`).catch(() => null),
    apiCall(`/api/responses${query}&limit=100`).catch(() => null)
  ])
  if (request !== state.workspaceRequest) return
  state.brand = brand
  state.chat = []
  state.selectedDoc = 0
  state.selectedChannels = []
  state.overview = overview
  state.questions = questions || []
  state.orders = orderData?.orders || []
  state.citations = citationData || emptyCitations()
  state.responses = responseData || emptyResponses()
  state.documents = (articles || []).slice().reverse().map(toDocument)
  closeModal()
}

/** 拉取当前账号的积分余额与流水 */
export async function loadCredits() {
  if (state.demo || !state.online) return
  try {
    state.credits = await apiCall('/api/credits')
  } catch (error) {
    /* 余额拉取失败不应影响主流程 */
    console.error(error)
  }
}

/** 单次采集的预估消耗：问题数 × 引擎数 × 单价 */
export function estimateCost(questionCount) {
  const unit = state.credits?.unitCost || 10
  const engines = Math.max(1, (state.overview?.engines || []).length || 1)
  return questionCount * engines * unit
}

export async function refreshOverview(silent = false) {
  if (!state.brand || state.demo) return
  try {
    state.overview = await apiCall(`/api/overview?brandId=${state.brand.id}&days=${daysOf(state.date)}`)
    if (!silent) toast('指标已刷新')
  } catch (error) {
    if (!silent) toast(error.message, 'error')
  }
}

export async function refreshSources(silent = false) {
  if (!state.brand || state.demo) return
  const query = `?brandId=${state.brand.id}`
  try {
    const [citationData, responseData] = await Promise.all([
      apiCall(`/api/citations${query}`),
      apiCall(`/api/responses${query}&limit=100`)
    ])
    state.citations = citationData
    state.responses = responseData
    if (!silent) toast('引用与回答数据已刷新')
  } catch (error) {
    if (!silent) toast(error.message, 'error')
  }
}

export async function changeDate(range) {
  state.date = range
  if (state.demo) {
    toast(`统计周期已切换为${range}（演示数据不随时间窗口变化）`)
    return
  }
  await refreshOverview(false)
}

export async function loadBrandStats() {
  if (!state.online || !state.brands.length) return
  state.statsLoading = true
  const list = state.brands.slice()
  try {
    const stats = await Promise.all(list.map(brand =>
      apiCall(`/api/overview?brandId=${brand.id}`).catch(() => null)))
    state.brandStats = Object.fromEntries(list.map((brand, index) => [brand.id, stats[index]]))
  } finally {
    state.statsLoading = false
  }
}

export async function createBrand(payload) {
  if (state.demo) {
    const brand = {
      id: Date.now(), name: payload.name, industry: payload.industry || '未分类',
      avatar: payload.name.slice(0, 1), color: '#e5e9ff', ink: '#5058b9'
    }
    state.brands.push(brand)
    state.brandStats[brand.id] = fixtures.emptyDemoOverview(brand, payload.questions?.length || 0)
    await openBrand(brand)
    if (payload.questions?.length) {
      state.questions = payload.questions.map((text, index) => ({
        id: brand.id + index, text, category: '自定义', avgRank: 0, mentionRate: 0,
        top3Rate: 0, pendingCollection: true, sampleSize: 0, seedSample: 0, realSample: 0
      }))
    }
    toast(`品牌工作台「${brand.name}」已创建（离线演示，不落库）`)
    return brand
  }
  const brand = await apiCall('/api/brands', { method: 'POST', body: JSON.stringify(payload) })
  state.brands.push(brand)
  await openBrand(brand)
  await loadBrandStats()
  toast(`品牌工作台「${brand.name}」已创建${payload.questions?.length ? `，含 ${payload.questions.length} 条监控问题` : ''}`)
  return brand
}

/** 添加竞品品牌：只进入「竞争格局」的比对集合，不创建新工作台，也不切换当前品牌 */
export async function addCompetitor(payload) {
  if (state.demo) {
    toast('离线演示不落库；从后端登录后可添加竞品', 'error')
    return null
  }
  const brand = await apiCall('/api/brands', {
    method: 'POST',
    body: JSON.stringify({ ...payload, competitor: true, questions: [] })
  })
  await refreshOverview(true)
  toast(`竞品「${brand.name}」已加入竞争格局比对`)
  return brand
}

/* ---------------- 采集 ---------------- */

export async function runCollect(questionId) {
  if (!state.brand) return
  if (state.demo) {
    toast('离线演示不调用真实引擎；从后端登录后可发起采集', 'error')
    return
  }
  const brandId = state.brand.id
  try {
    const engines = await apiCall('/api/engines')
    const ready = engines.filter(engine => engine.configured)
    if (!ready.length) {
      toast('还没有可用引擎，先在面板里填入密钥', 'error')
      return 'need-key'
    }
    toast(`正在调用 ${ready.map(engine => engine.name).join('、')} 采集真实回答，请稍候…`)
    const report = await apiCall('/api/collect', {
      method: 'POST',
      body: JSON.stringify({ brandId, limit: 3, questionIds: questionId ? [questionId] : undefined })
    })
    if (state.brand.id !== brandId) return
    const query = `?brandId=${brandId}`
    const [questions, overview, citationData, responseData] = await Promise.all([
      apiCall(`/api/questions${query}`),
      apiCall(`/api/overview${query}`),
      apiCall(`/api/citations${query}`),
      apiCall(`/api/responses${query}&limit=100`)
    ])
    if (state.brand.id !== brandId) return
    state.questions = questions
    state.overview = overview
    state.citations = citationData
    state.responses = responseData
    const failed = report.failed ? `，${report.failed} 条失败` : ''
    const spent = report.charged != null ? `，扣 ${report.charged} 积分` : ''
    const back = report.refunded ? `（失败已退回 ${report.refunded}）` : ''
    await loadCredits()
    toast(`采集完成：成功 ${report.success} 条${failed}${spent}${back}`, report.success ? 'success' : 'error')
  } catch (error) {
    toast(error.message, 'error')
  }
}

export async function collectResponses(questionId) {
  const brandId = state.brand?.id
  if (state.demo) {
    return (state.responses.items || []).filter(item => {
      const question = state.questions.find(q => q.id === questionId)
      return !question || item.question === question.text
    }).slice(0, 10)
  }
  const result = await apiCall(`/api/responses?brandId=${brandId}&questionId=${questionId}&limit=10`)
  if (state.brand?.id !== brandId) return []
  return result.items
}

/* ---------------- 监控问题 ---------------- */

export async function saveQuestions(texts) {
  const brandId = state.brand?.id
  if (state.demo) {
    state.questions = texts.map((text, index) => ({
      id: Date.now() + index, text, category: '自定义', avgRank: 0, mentionRate: 0, top3Rate: 0,
      pendingCollection: true, sampleSize: 0, seedSample: 0, realSample: 0
    }))
    toast(`已保存 ${texts.length} 条问题（离线演示）`)
    return
  }
  const data = await apiCall('/api/questions', { method: 'PUT', body: JSON.stringify({ brandId, texts }) })
  state.questions = await apiCall(`/api/questions?brandId=${brandId}`)
  toast(`已保存 ${data.saved} 条问题`)
}

/* ---------------- 稿件 ---------------- */

export async function createArticle(title, agentLogId) {
  const brandId = state.brand?.id
  if (!title) { toast('请输入稿件标题', 'error'); return }
  if (state.demo) {
    state.documents.unshift({
      id: Date.now(), title, status: '草稿', time: '刚刚', updatedAt: new Date().toISOString(),
      body: '', createdBy: state.user?.username || 'demo'
    })
    state.selectedDoc = 0
    state.writingTab = '稿件工作台'
    toast('草稿已创建（离线演示）')
    return
  }
  const article = await apiCall('/api/articles', { method: 'POST', body: JSON.stringify({ brandId, title, agentLogId }) })
  if (state.brand?.id !== brandId) return
  state.documents.unshift(toDocument(article))
  state.selectedDoc = 0
  state.writingTab = '稿件工作台'
  toast('草稿已创建')
}

function replaceDocument(article) {
  const index = state.documents.findIndex(doc => doc.id === article.id)
  if (index >= 0) state.documents[index] = toDocument(article)
  return article
}

export async function saveArticle(doc, title, content) {
  if (!doc) return null
  const cleanTitle = String(title || '').trim()
  if (!cleanTitle) { toast('请填写稿件标题', 'error'); return null }
  if (state.demo) {
    doc.title = cleanTitle
    doc.content = content
    doc.body = content
    doc.time = '刚刚'
    toast('草稿已保存（离线演示）')
    return doc
  }
  const article = await apiCall('/api/articles', {
    method: 'PUT',
    body: JSON.stringify({ brandId: state.brand.id, id: doc.id, title: cleanTitle, content, updatedAt: doc.updatedAt })
  })
  replaceDocument(article)
  return article
}

export async function submitArticle(doc, title, content) {
  if (!doc) return
  if (!String(content || '').trim()) throw new Error('请填写稿件正文')
  if (state.demo) {
    doc.status = '待审核'
    doc.submittedAt = new Date().toISOString()
    doc.body = content
    toast('送审状态为离线演示')
    return
  }
  const saved = await saveArticle(doc, title, content)
  if (!saved) return
  const article = await apiCall(`/api/articles/${saved.id}/submit`, {
    method: 'POST',
    body: JSON.stringify({ brandId: state.brand.id, updatedAt: saved.updatedAt })
  })
  replaceDocument(article)
  toast('稿件已提交审核')
}

export async function reviewArticle(doc, approved, note) {
  if (!doc) return
  if (state.demo) {
    doc.status = approved ? '已通过' : '已退回'
    doc.reviewNote = note
    doc.reviewedBy = state.user?.username
    doc.reviewedAt = new Date().toISOString()
    toast(approved ? '审核已通过（离线演示）' : '稿件已退回编辑（离线演示）')
    return
  }
  const article = await apiCall(`/api/articles/${doc.id}/review`, {
    method: 'POST',
    body: JSON.stringify({ brandId: state.brand.id, approved, note, updatedAt: doc.updatedAt })
  })
  replaceDocument(article)
  toast(approved ? '审核已通过' : '稿件已退回编辑')
}

export async function articleEvidence(articleId) {
  return apiCall(`/api/articles/${articleId}/evidence?brandId=${state.brand.id}`)
}

/* ---------------- 发稿 ---------------- */

export async function publish(articleId, channelIds, confirmed) {
  const brandId = state.brand?.id
  if (state.demo) {
    const article = state.documents.find(doc => doc.id === articleId)
    const created = state.channels.filter(channel => channelIds.includes(channel.id)).map((channel, index) => ({
      id: Date.now() + index,
      code: `ORD-DEMO-${String(index + 1).padStart(3, '0')}`,
      articleId, articleTitle: article?.title || '未命名稿件',
      channelId: channel.id, channelName: channel.name, status: '待处理', cost: channel.price,
      createdBy: state.user?.username, createdAt: new Date().toISOString()
    }))
    state.orders.unshift(...created)
    state.selectedChannels = []
    state.distributionTab = '发布工单'
    toast(`已创建 ${created.length} 个工单，预计合计 ¥${created.reduce((s, o) => s + o.cost, 0).toLocaleString('zh-CN')}（离线演示）`)
    return
  }
  const data = await apiCall('/api/orders', { method: 'POST', body: JSON.stringify({ brandId, articleId, channelIds, confirmed }) })
  state.orders.unshift(...data.orders.slice().reverse())
  state.selectedChannels = []
  state.distributionTab = '发布工单'
  toast(`已创建 ${data.created} 个工单，预计合计 ¥${Number(data.totalCost).toLocaleString('zh-CN')}`)
}

export async function resolveOrder(order, payload) {
  if (state.demo) {
    order.status = payload.registered ? '已登记发布' : '已作废'
    order.publicationUrl = payload.url
    order.resolutionNote = payload.note
    order.resolvedBy = state.user?.username
    order.resolvedAt = new Date().toISOString()
    toast(payload.registered ? '已登记发布链接（离线演示）' : '工单已作废（离线演示）')
    return
  }
  const updated = await apiCall(`/api/orders/${order.id}/resolve`, {
    method: 'POST',
    body: JSON.stringify({ brandId: state.brand.id, ...payload })
  })
  const index = state.orders.findIndex(item => item.id === updated.id)
  if (index >= 0) state.orders[index] = updated
  toast(payload.registered ? '已登记发布链接' : '工单已作废')
}

/* ---------------- Agent ---------------- */

export async function sendAgent(text, retryTurn) {
  const chat = state.chat
  if (chat.some(message => message.pending)) return
  const content = String(retryTurn == null ? text : chat[retryTurn - 1]?.text || '').trim()
  if (!content) return
  if (!state.online) { toast('请登录后使用智能体', 'error'); return }

  const turn = retryTurn ?? chat.length + 1
  // 必须用 reactive 包装：chat 是 reactive 数组，但直接改原始对象会绕过 Proxy，
  // 异步返回后赋值 answer/pending 不会触发视图更新，界面会一直停在"正在查询…"。
  const message = reactive({ role: 'agent', pending: true })
  if (retryTurn == null) {
    chat.push({ role: 'user', text: content }, message)
  } else {
    chat[turn] = message
  }
  try {
    message.answer = await apiCall('/api/agent/chat', {
      method: 'POST',
      body: JSON.stringify({ brandId: state.brand.id, message: content })
    })
  } catch (error) {
    message.error = error.message
  }
  message.pending = false
}

export async function agentKnowledge() {
  return apiCall(`/api/agent/knowledge?brandId=${state.brand.id}`)
}

/** 资料库分类视图：六个卡片各自的条目与计数 */
export async function knowledgeLibrary() {
  return apiCall(`/api/agent/knowledge/library?brandId=${state.brand.id}`)
}

export async function agentHistory() {
  return apiCall(`/api/agent/history?brandId=${state.brand.id}`)
}

export async function engineList() {
  return apiCall('/api/engines')
}

export { API }
