export function money(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

export function displayTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.valueOf()) ? value : date.toLocaleString('zh-CN', { hour12: false })
}

/** 纯文本按行拆段，供模板用 v-for 渲染，避免把后端文本当 HTML 注入 */
export function textLines(text) {
  return String(text || '').split(/\n+/).filter(line => line.trim())
}

/** 后端可能返回 HTML（contentFormat=html），编辑器只接受纯文本，这里转一次 */
export function htmlToText(html) {
  const template = document.createElement('template')
  template.innerHTML = String(html || '')
  template.content.querySelectorAll('script, style').forEach(node => node.remove())
  template.content.querySelectorAll('p, h2, h3, li, blockquote, br').forEach(node => node.after('\n'))
  return template.content.textContent.trim()
}
