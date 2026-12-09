export const navSections = [
  { label: '工作台', items: [['overview', 'dashboard', '品牌总览']] },
  { label: '监测与洞察', items: [['monitoring', 'radar', '中立监测'], ['insights', 'insight', '洞察分析']] },
  { label: '内容与增长', items: [['writing', 'edit', '循证写作'], ['distribution', 'megaphone', '精准发稿'], ['attribution', 'route', '效果归因']] },
  { label: '智能工具', items: [['agent', 'bot', 'GEO Agent'], ['commerce', 'cart', '电商商品卡']] },
  { label: '其他', items: [['diagnosis', 'scan', '单次诊断'], ['workspaces', 'layers', '多品牌工作台']] }
]

export const routeMeta = {
  overview: ['工作台', '品牌总览'],
  monitoring: ['监测与洞察', '中立监测'],
  insights: ['监测与洞察', '洞察分析'],
  writing: ['内容与增长', '循证写作'],
  distribution: ['内容与增长', '精准发稿'],
  attribution: ['内容与增长', '效果归因'],
  agent: ['智能工具', 'GEO Agent'],
  commerce: ['智能工具', '电商商品卡'],
  diagnosis: ['其他', '单次诊断'],
  workspaces: ['其他', '多品牌工作台']
}

export const engineColors = {
  豆包: '#1a73e8',
  DeepSeek: '#a142f4',
  腾讯元宝: '#188038',
  通义千问: '#f9ab00',
  文心一言: '#12b5cb'
}

export const engineClass = {
  豆包: 'doubao',
  DeepSeek: 'deepseek',
  腾讯元宝: 'yuanbao',
  通义千问: 'qwen',
  文心一言: 'wenxin'
}
