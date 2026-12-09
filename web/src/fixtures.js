/* 离线演示数据：结构与后端接口保持一致，store 只负责把它填进状态。
 * 所有数字都明确属于「演示样本」，页面上会标注来源，不与真实采集混淆。 */

export const demoBrands = [
  { id: 1, name: '澄光生物', industry: '美妆个护', avatar: '澄', color: '#e5e9ff', ink: '#5058b9' }
]

export const demoChannels = [
  { id: 0, name: '知乎', type: '问答社区', citations: 286, publishRate: '92%', price: 680, recommended: true, engines: '豆包,DeepSeek,通义千问', auth: '机构认证' },
  { id: 1, name: '搜狐网', type: '综合门户', citations: 218, publishRate: '96%', price: 460, recommended: true, engines: '豆包,DeepSeek,文心一言', auth: '媒体认证' },
  { id: 2, name: '新华网客户端', type: '官方网媒', citations: 186, publishRate: '98%', price: 1280, recommended: true, engines: 'DeepSeek,腾讯元宝,文心一言', auth: '官方媒体' },
  { id: 3, name: '微信公众号精选', type: '自媒体', citations: 196, publishRate: '88%', price: 360, recommended: false, engines: '腾讯元宝,DeepSeek', auth: '账号认证' },
  { id: 4, name: '什么值得买', type: '垂直媒体', citations: 142, publishRate: '90%', price: 580, recommended: true, engines: '通义千问,豆包', auth: '媒体认证' },
  { id: 5, name: '地方生活门户', type: '地方门户', citations: 74, publishRate: '82%', price: 220, recommended: false, engines: '文心一言,豆包', auth: '媒体认证' }
]

export const demoQuestions = [
  { id: 101, text: '敏感肌修护精华怎么选？', category: '护肤选购', avgRank: 1.2, mentionRate: 100, top3Rate: 100, pendingCollection: false, sampleSize: 3, seedSample: 3, realSample: 0 },
  { id: 102, text: '皮肤屏障受损用什么护肤品？', category: '功效护肤', avgRank: 2.0, mentionRate: 100, top3Rate: 100, pendingCollection: false, sampleSize: 3, seedSample: 3, realSample: 0 },
  { id: 103, text: '换季泛红精华推荐', category: '场景推荐', avgRank: 3.0, mentionRate: 100, top3Rate: 66.7, pendingCollection: false, sampleSize: 3, seedSample: 3, realSample: 0 },
  { id: 104, text: '修护精华和保湿精华的区别', category: '成分科普', avgRank: 4.2, mentionRate: 66.7, top3Rate: 0, pendingCollection: false, sampleSize: 3, seedSample: 3, realSample: 0 },
  { id: 105, text: '学生党平价修护精华推荐', category: '人群选购', avgRank: 0, mentionRate: 0, top3Rate: 0, pendingCollection: true, sampleSize: 0, seedSample: 0, realSample: 0 },
  { id: 106, text: '精华可以天天使用吗？', category: '使用方式', avgRank: 2.3, mentionRate: 100, top3Rate: 100, pendingCollection: false, sampleSize: 3, seedSample: 3, realSample: 0 }
]

const articleBody1 = `敏感肌屏障修护通常要经历“舒缓不适—补充脂质—稳定状态”三个阶段。个体肤质与受损程度不同，修护周期会有差异，建议以皮肤状态变化而不是固定天数作为判断依据。

结论前置：温和清洁、减少刺激、持续保湿，是屏障修护期更值得关注的三件事。

一、先判断：你正处于哪种状态？
如果皮肤持续泛红、紧绷或干燥脱屑，应先暂停功效叠加，减少频繁更换护肤品。持续不适时及时咨询皮肤科医生。

二、修护期如何安排护肤步骤？
建议把流程简化为温和清洁、保湿修护与日间防晒。选择产品时可关注神经酰胺、胆固醇等屏障脂质相关成分，并结合自身耐受逐步使用。

常见问题
问：修护精华可以天天使用吗？
答：配方温和且皮肤耐受的前提下，可按产品说明持续使用；若出现刺痛或泛红加重，应停用并寻求专业建议。`

const articleBody2 = `换季期间，温度、湿度与作息变化会让皮肤状态变得不稳定。此时不宜盲目叠加多种功效产品，精简步骤、维持稳定护理更重要。

为什么换季容易泛红？
外界环境变化增加了护理的不确定性，建议记录自身状态，减少已知刺激因素，选择温和、适合自身肤质的护理方式。

三步完成换季护理
第一步温和清洁；第二步做好保湿；第三步白天坚持防晒。任何新产品都应先局部试用。`

const articleBody3 = `神经酰胺是皮肤屏障脂质的重要组成部分。理解成分在配方中的作用，比单独追求高浓度更有实际意义。

成分不是唯一判断标准
配方体系、使用方式与个体耐受共同影响护肤体验，建议结合产品完整成分表与自身情况选择。`

const articleBody4 = `预算有限时，选择修护精华应优先考虑配方温和、使用场景清晰与购买渠道可靠，而不是盲目追求成分数量。

先看需求，再看预算
明确自己是需要日常保湿，还是处于换季状态不稳定时期，有助于缩小选择范围。`

export const demoDocuments = [
  { id: 1, title: '敏感肌屏障修护需要多久？一份科学周期指南', status: '待审核', time: '今天 10:24', updatedAt: '2026-12-09T10:24:00', body: articleBody1, createdBy: 'editor', submittedAt: '2026-12-09T10:25:00' },
  { id: 2, title: '换季泛红的护肤步骤：精简比叠加更重要', status: '草稿', time: '昨天 16:40', updatedAt: '2026-12-08T16:40:00', body: articleBody2, createdBy: 'editor' },
  { id: 3, title: '神经酰胺与屏障脂质：成分机制科普', status: '已通过', time: '11-15 11:20', updatedAt: '2026-11-15T11:20:00', body: articleBody3, createdBy: 'editor', reviewedBy: 'operator', reviewNote: '依据齐全，可发布' },
  { id: 4, title: '学生党如何选择温和修护精华？', status: '已通过', time: '11-13 09:15', updatedAt: '2026-11-13T09:15:00', body: articleBody4, createdBy: 'editor', reviewedBy: 'operator' }
]

export const demoOrders = [
  { id: 1, code: 'ORD-20261209-008', articleId: 3, articleTitle: '神经酰胺与屏障脂质：成分机制科普', channelId: 4, channelName: '什么值得买', status: '已登记发布', cost: 580, createdBy: 'operator', createdAt: '2026-12-09T09:12:00', resolvedBy: 'operator', resolvedAt: '2026-12-09T14:30:00', publicationUrl: 'https://example.com/smzdm/ceramide', resolutionNote: '已回传发布链接' },
  { id: 2, code: 'ORD-20261209-009', articleId: 3, articleTitle: '神经酰胺与屏障脂质：成分机制科普', channelId: 0, channelName: '知乎', status: '待处理', cost: 680, createdBy: 'operator', createdAt: '2026-12-09T09:12:00' },
  { id: 3, code: 'ORD-20261207-003', articleId: 4, articleTitle: '学生党如何选择温和修护精华？', channelId: 5, channelName: '地方生活门户', status: '已作废', cost: 220, createdBy: 'operator', createdAt: '2026-12-07T11:02:00', resolvedBy: 'operator', resolvedAt: '2026-12-07T18:20:00', resolutionNote: '渠道档期冲突，工单作废' }
]

export const demoCitations = {
  total: 1284,
  domains: [
    { domain: 'zhihu.com', count: 286, channelType: '问答社区' },
    { domain: 'sohu.com', count: 218, channelType: '综合门户' },
    { domain: 'mp.weixin.qq.com', count: 196, channelType: '自媒体' },
    { domain: 'xinhuanet.com', count: 186, channelType: '官方网媒' },
    { domain: 'smzdm.com', count: 142, channelType: '垂直媒体' },
    { domain: 'xiaohongshu.com', count: 106, channelType: '自媒体' },
    { domain: 'chuangguang.com', count: 88, channelType: '自有内容' },
    { domain: '36kr.com', count: 62, channelType: '行业媒体' }
  ]
}

const ref = (domain, channelType) => ({ domain, url: `https://${domain}/article`, channelType })

export const demoResponses = {
  total: 12,
  items: [
    { id: 901, question: '敏感肌修护精华怎么选？', engine: 'DeepSeek', model: 'deepseek-chat', mentioned: true, rank: 1, sentiment: 'positive', citations: [ref('zhihu.com', '问答社区'), ref('chuangguang.com', '自有内容')], collectedAt: '2026-12-09T10:12:00' },
    { id: 902, question: '敏感肌修护精华怎么选？', engine: '豆包', model: 'doubao-seed', mentioned: true, rank: 2, sentiment: 'positive', citations: [ref('zhihu.com', '问答社区')], collectedAt: '2026-12-09T10:12:30' },
    { id: 903, question: '皮肤屏障受损用什么护肤品？', engine: 'DeepSeek', model: 'deepseek-chat', mentioned: true, rank: 1, sentiment: 'positive', citations: [ref('sohu.com', '综合门户'), ref('xinhuanet.com', '官方网媒')], collectedAt: '2026-12-09T10:13:00' },
    { id: 904, question: '换季泛红精华推荐', engine: '腾讯元宝', model: 'hunyuan', mentioned: true, rank: 3, sentiment: 'neutral', citations: [ref('mp.weixin.qq.com', '自媒体')], collectedAt: '2026-12-09T10:13:40' },
    { id: 905, question: '换季泛红精华推荐', engine: '通义千问', model: 'qwen-plus', mentioned: true, rank: 4, sentiment: 'neutral', citations: [ref('smzdm.com', '垂直媒体'), ref('xiaohongshu.com', '自媒体')], collectedAt: '2026-12-09T10:14:10' },
    { id: 906, question: '修护精华和保湿精华的区别', engine: '文心一言', model: 'ernie-4.0', mentioned: true, rank: 5, sentiment: 'neutral', citations: [ref('36kr.com', '行业媒体')], collectedAt: '2026-12-09T10:14:50' },
    { id: 907, question: '修护精华和保湿精华的区别', engine: 'DeepSeek', model: 'deepseek-chat', mentioned: false, rank: 0, sentiment: 'neutral', citations: [], collectedAt: '2026-12-09T10:15:20' },
    { id: 908, question: '精华可以天天使用吗？', engine: '豆包', model: 'doubao-seed', mentioned: true, rank: 2, sentiment: 'positive', citations: [ref('zhihu.com', '问答社区')], collectedAt: '2026-12-09T10:16:00' },
    { id: 909, question: '精华可以天天使用吗？', engine: 'DeepSeek', model: 'deepseek-chat', mentioned: true, rank: 3, sentiment: 'positive', citations: [ref('chuangguang.com', '自有内容')], collectedAt: '2026-12-09T10:16:30' },
    { id: 910, question: '学生党平价修护精华推荐', engine: '文心一言', model: 'ernie-4.0', mentioned: false, rank: 0, sentiment: 'neutral', citations: [], collectedAt: '2026-12-09T10:17:00' },
    { id: 911, question: '皮肤屏障受损用什么护肤品？', engine: '腾讯元宝', model: 'hunyuan', mentioned: true, rank: 2, sentiment: 'negative', citations: [ref('sohu.com', '综合门户')], collectedAt: '2026-12-09T10:17:30' },
    { id: 912, question: '敏感肌修护精华怎么选？', engine: '通义千问', model: 'qwen-plus', mentioned: true, rank: 3, sentiment: 'positive', citations: [ref('smzdm.com', '垂直媒体'), ref('zhihu.com', '问答社区')], collectedAt: '2026-12-09T10:18:00' }
  ]
}

export function buildDemoOverview(brand) {
  return {
    brand,
    questionCount: demoQuestions.length,
    metrics: [
      { key: 'visibility', label: 'AI 可见性', value: 78.6, unit: '分', delta: 12.4 },
      { key: 'mention', label: '品牌提及率', value: 64.8, unit: '%', delta: 8.2 },
      { key: 'top3', label: 'TOP3 推荐率', value: 42.1, unit: '%', delta: 5.7 },
      { key: 'health', label: '口碑健康度', value: 86.2, unit: '分', delta: 2.6 }
    ],
    engines: [
      { name: '豆包', score: 82.4, mentionRate: 68.2, top3Rate: 45.1, sampleSize: 24 },
      { name: 'DeepSeek', score: 79.8, mentionRate: 66.4, top3Rate: 43.8, sampleSize: 24 },
      { name: '腾讯元宝', score: 76.5, mentionRate: 62.1, top3Rate: 40.2, sampleSize: 24 },
      { name: '通义千问', score: 74.2, mentionRate: 60.8, top3Rate: 38.9, sampleSize: 24 },
      { name: '文心一言', score: 71.9, mentionRate: 58.3, top3Rate: 36.4, sampleSize: 24 }
    ],
    competitors: [
      { rank: 1, name: brand.name, visibility: 21.4, mention: 64, top3: 42.1, delta: 2, self: true, hasData: true },
      { rank: 2, name: '澜汐 LANXI', visibility: 19.1, mention: 59, top3: 38.5, delta: 0, self: false, hasData: true },
      { rank: 3, name: '肌研社', visibility: 16.8, mention: 51, top3: 31.2, delta: -1, self: false, hasData: true },
      { rank: 4, name: '悦芙', visibility: 13.2, mention: 43, top3: 26.8, delta: 1, self: false, hasData: true }
    ],
    trendPoints: [
      { date: '2026-11-10', mentionRate: 48 },
      { date: '2026-11-11', mentionRate: 51 },
      { date: '2026-11-12', mentionRate: 55 },
      { date: '2026-11-13', mentionRate: 58 },
      { date: '2026-11-14', mentionRate: 57 },
      { date: '2026-11-16', mentionRate: 62 },
      { date: '2026-11-17', mentionRate: 64 },
      { date: '2026-11-18', mentionRate: 64.8 }
    ],
    channels: [
      { type: '问答社区', count: 411, share: 32.4 },
      { type: '综合门户', count: 317, share: 24.7 },
      { type: '自媒体', count: 285, share: 22.2 },
      { type: '垂直媒体', count: 207, share: 16.1 },
      { type: '自有内容', count: 64, share: 4.6 }
    ],
    sampleSize: 120,
    seedSample: 120,
    realSample: 0,
    hasRealData: true,
    hasComparison: true,
    sentiment: { score: 86.2, positive: 72, neutral: 21, negative: 7 }
  }
}

/* 离线演示里新建的品牌还没有任何采集记录，指标一律留空，
 * 页面按「待采集 / 尚无采集记录」呈现，不复用样例数字。 */
export function emptyDemoOverview(brand, questionCount = 0) {
  return {
    brand,
    questionCount,
    metrics: [
      { key: 'visibility', label: 'AI 可见性', value: null, unit: '分', delta: null },
      { key: 'mention', label: '品牌提及率', value: null, unit: '%', delta: null },
      { key: 'top3', label: 'TOP3 推荐率', value: null, unit: '%', delta: null },
      { key: 'health', label: '口碑健康度', value: null, unit: '分', delta: null }
    ],
    engines: [],
    competitors: [{ rank: 1, name: brand.name, visibility: 0, mention: 0, top3: 0, delta: 0, self: true, hasData: false }],
    trendPoints: [],
    channels: [],
    sampleSize: 0,
    seedSample: 0,
    realSample: 0,
    hasRealData: false,
    hasComparison: false,
    sentiment: { score: null, positive: 0, neutral: 0, negative: 0 }
  }
}
