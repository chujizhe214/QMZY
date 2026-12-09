import { shallowRef, reactive } from 'vue'

/** 弹窗：组件 + props，由 ModalHost 统一渲染，避免各页面各写一套遮罩 */
export const modal = shallowRef(null)

export function openModal(component, props = {}, options = {}) {
  modal.value = { component, props, options }
}

export function closeModal() {
  modal.value = null
}

export const toasts = reactive([])

/** 相同文案 3 秒内不重复堆叠，避免连点出现一墙提示 */
export function toast(message, type = 'success') {
  const text = String(message ?? '')
  if (toasts.some(item => item.message === text && !item.leaving)) return
  const id = Date.now() + Math.random()
  toasts.push({ id, message: text, type, leaving: false })
  setTimeout(() => {
    const item = toasts.find(t => t.id === id)
    if (item) item.leaving = true
    setTimeout(() => {
      const index = toasts.findIndex(t => t.id === id)
      if (index >= 0) toasts.splice(index, 1)
    }, 220)
  }, 3000)
}
