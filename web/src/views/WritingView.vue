<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  articleEvidence, canEdit, canOperate, knowledgeLibrary, saveArticle, state, submitArticle
} from '@/store'
import { openModal, toast } from '@/ui'
import PageHeading from '@/components/PageHeading.vue'
import Tabs from '@/components/Tabs.vue'
import Icon from '@/components/Icon.vue'
import NewWritingModal from '@/components/modals/NewWritingModal.vue'
import ReviewModal from '@/components/modals/ReviewModal.vue'
import ArticleEvidenceModal from '@/components/modals/ArticleEvidenceModal.vue'
import SimpleInfoModal from '@/components/modals/SimpleInfoModal.vue'
import KnowledgeModal from '@/components/modals/KnowledgeModal.vue'

const router = useRouter()
const TABS = ['稿件工作台', '内容规划', '品牌资料库']
const title = ref('')
const content = ref('')
const busy = ref(false)

const doc = computed(() => state.documents[state.selectedDoc])

function syncDraft() {
  title.value = doc.value?.title || ''
  content.value = doc.value?.body || ''
}

watch(() => [state.selectedDoc, state.documents], syncDraft, { immediate: true, deep: true })

const editable = computed(() => canEdit() && ['草稿', '已退回'].includes(doc.value?.status))

const trail = computed(() => {
  const item = doc.value
  if (!item) return ''
  return [
    item.createdBy && `创建人 ${item.createdBy}`,
    item.submittedAt && `送审 ${new Date(item.submittedAt).toLocaleString('zh-CN', { hour12: false })}`,
    item.reviewedAt && `审核 ${new Date(item.reviewedAt).toLocaleString('zh-CN', { hour12: false })} · ${item.reviewedBy || ''}`
  ].filter(Boolean).join(' · ')
})

const wordCount = computed(() => String(content.value || '').length)

function selectDoc(index) {
  state.selectedDoc = index
  state.verified = false
}

async function save() {
  if (busy.value) return
  busy.value = true
  try {
    const saved = await saveArticle(doc.value, title.value, content.value)
    if (saved) syncDraft()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}

async function submit() {
  if (busy.value) return
  busy.value = true
  try {
    await submitArticle(doc.value, title.value, content.value)
    syncDraft()
  } catch (error) {
    toast(error.message, 'error')
  } finally {
    busy.value = false
  }
}

async function openEvidence() {
  try {
    const evidence = await articleEvidence(doc.value.id)
    openModal(ArticleEvidenceModal, { evidence })
  } catch (error) {
    toast(error.message, 'error')
  }
}

// 这套周计划是界面样例：固定排期写死在代码里，不代表真实排期
const planDays = [
  { day: '周一', date: '11/16', tasks: [{ text: '成分机制科普', state: '已发布', tone: 'teal' }] },
  { day: '周二', date: '11/17', tasks: [{ text: '屏障修护周期', state: '待审核' }] },
  { day: '周三', date: '11/18', tasks: [{ text: '换季泛红指南', state: '写作中' }] },
  { day: '周四', date: '11/19', tasks: [{ text: '小红书实测脚本', state: '待创作', tone: 'teal' }] },
  { day: '周五', date: '11/20', tasks: [{ text: '平价精华选购', state: '待写作' }] },
  { day: '周六', date: '11/21', tasks: [] },
  { day: '周日', date: '11/22', tasks: [] }
]

// 六个资料库分类都有真实条目（knowledge_entry 表，按 code 前缀归类）。
// 计数与条目全部来自后端，界面不再写死 36/18/128 这类数字。
const LIBRARY_ICONS = {
  BRAND: 'book', PRODUCT: 'file', COMPLIANCE: 'shield', SOURCE: 'link', ENTITY: 'users', ASSET: 'image'
}
const library = ref(null)
const libraryLoading = ref(false)

async function loadLibrary() {
  if (!state.online || libraryLoading.value) return
  libraryLoading.value = true
  try {
    library.value = await knowledgeLibrary()
  } catch (error) {
    /* 拉取失败时保持空数据，卡片显示「未接入」而不是假数字 */
    console.error(error)
  } finally {
    libraryLoading.value = false
  }
}

// 内容规划三张卡的统计：全部按当前工作台的真实稿件与监测问题计算，
// 没有对应数据源的（内容模板）如实标注未接入。
const planStats = computed(() => {
  const docs = state.documents || []
  const done = docs.filter(item => item.status === '已通过' || item.status === '已发布').length
  const gaps = (state.questions || []).filter(q => !q.pendingCollection && q.top3Rate < 100).length
  return {
    total: docs.length,
    done,
    rate: docs.length ? Math.round(done * 100 / docs.length) : 0,
    gaps
  }
})

const assets = computed(() => {
  const categories = library.value?.categories || []
  if (!categories.length) {
    return [['book', '品牌资料库', '登录后端后可查看真实条目。', libraryLoading.value ? '读取中…' : '未接入', '—', null]]
  }
  return categories.map(category => [
    LIBRARY_ICONS[category.key] || 'book',
    category.label,
    category.hint,
    `${category.count} 个条目`,
    category.count ? '已接入' : '暂无',
    category.key
  ])
})

function openAsset(key) {
  if (!state.online) {
    openModal(SimpleInfoModal, { title: '品牌资料库', message: '离线演示模式不读取资料库，从后端登录后可查看真实条目。' })
    return
  }
  if (!key) return
  const category = (library.value?.categories || []).find(item => item.key === key)
  if (!category) return
  openModal(KnowledgeModal, {
    title: category.label,
    hint: category.hint,
    entries: category.items
  })
}

// 切到资料库标签时再拉一次，保证新入库的条目能立刻看到
watch(() => state.writingTab, tab => {
  if (tab === '品牌资料库') loadLibrary()
})
loadLibrary()
</script>

<template>
  <PageHeading title="循证写作" desc="编辑保存并送审，运营核对依据后通过或退回。">
    <button v-if="canEdit()" class="button primary" type="button" @click="openModal(NewWritingModal)">
      <Icon name="plus" />新建稿件
    </button>
  </PageHeading>

  <Tabs :items="TABS" :model-value="state.writingTab" @update:model-value="state.writingTab = $event" />

  <template v-if="state.writingTab === '稿件工作台'">
    <div v-if="!doc" class="card empty-state">
      <p>当前品牌还没有稿件。</p>
      <p class="form-help">
        {{ canEdit() ? '点右上角「新建稿件」创建第一篇，填写正文后才能提交审核。' : '稿件由编辑创建并提交审核，审核通过后会出现在这里。' }}
      </p>
    </div>

    <div v-else class="card writer-layout">
      <aside class="document-list">
        <div class="document-list-title">稿件</div>
        <button v-for="(item, index) in state.documents" :key="item.id" type="button" class="document-item"
                :class="{ active: index === state.selectedDoc }" @click="selectDoc(index)">
          <strong>{{ item.title }}</strong>
          <small>{{ item.status }} · {{ item.time }}</small>
        </button>
      </aside>

      <section class="workspace-editor" aria-label="稿件工作台">
        <div class="editor-toolbar">
          <span class="status-pill" :class="doc.status === '已通过' ? 'success' : 'neutral'">{{ doc.status }}</span>
          <span class="editor-save">{{ doc.time }} · {{ wordCount }} 字</span>
          <template v-if="editable">
            <button class="button small" type="button" :disabled="busy" @click="save">保存草稿</button>
            <button class="button small primary" type="button" :disabled="busy" @click="submit">提交审核</button>
          </template>
          <button v-else-if="canOperate() && doc.status === '待审核'" class="button small primary" type="button"
                  @click="openModal(ReviewModal, { doc })">审核稿件</button>
          <button v-else-if="canOperate() && doc.status === '已通过' && state.channels.length" class="button small primary"
                  type="button" @click="router.push({ name: 'distribution' })">前往发稿</button>
        </div>

        <label class="form-label" for="editor-title">稿件标题</label>
        <input id="editor-title" v-model="title" class="input" maxlength="150" :readonly="!editable" required>

        <label class="form-label mt-16" for="editor-content">稿件正文</label>
        <textarea id="editor-content" v-model="content" class="textarea" maxlength="8000" rows="16" :readonly="!editable" />

        <p v-if="trail" class="form-help workflow-meta">{{ trail }}</p>
        <button v-if="doc.agentLogId" class="button small mt-16" type="button" @click="openEvidence">查看稿件依据</button>
        <div v-if="doc.reviewNote" class="evidence-card mt-16">
          <strong>审核意见</strong>
          <p>{{ doc.reviewNote }}</p>
        </div>
      </section>
    </div>
  </template>

  <template v-else-if="state.writingTab === '内容规划'">
    <article class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">本周内容排期</h3>
          <p class="card-subtitle">规划思路：选题由监测缺口与问题优先级驱动，先补「未被推荐」的高价值问题</p>
        </div>
        <button class="button small primary" type="button" @click="openModal(NewWritingModal)">
          <Icon name="plus" />添加选题
        </button>
      </div>
      <div class="demo-note" style="margin:0 22px 6px">
        <Icon name="info" :size="13" /> 下面的周排期是固定样例，用来展示界面形态；真实排期需要由监测缺口自动生成，尚未接入。
      </div>
      <div class="card-body">
        <div class="calendar-list">
          <div v-for="day in planDays" :key="day.date" class="calendar-day">
            <strong>{{ day.day }}<br>{{ day.date }}</strong>
            <div v-for="task in day.tasks" :key="task.text" class="calendar-task" :class="task.tone">
              {{ task.text }}<br>{{ task.state }}
            </div>
          </div>
        </div>
      </div>
    </article>

    <section class="grid grid-3 mt-16">
      <article class="card metric-card">
        <div class="metric-top"><span>工作台稿件</span><span class="metric-icon purple"><Icon name="calendar" /></span></div>
        <div class="metric-value" style="margin-top:12px">{{ planStats.total }}<small>篇</small></div>
        <p class="card-subtitle">已完成 {{ planStats.done }} 篇 · 完成率 {{ planStats.rate }}%</p>
      </article>
      <article class="card metric-card">
        <div class="metric-top"><span>高优先级选题</span><span class="metric-icon orange"><Icon name="target" /></span></div>
        <div class="metric-value" style="margin-top:12px">{{ planStats.gaps }}<small>个</small></div>
        <p class="card-subtitle">来自未进前三推荐位的问题</p>
      </article>
      <article class="card metric-card">
        <div class="metric-top"><span>内容模板</span><span class="metric-icon teal"><Icon name="file" /></span></div>
        <div class="metric-value" style="margin-top:12px">未接入</div>
        <p class="card-subtitle">模板库尚未建立，暂不显示数量</p>
      </article>
    </section>

    <article class="card mt-16">
      <div class="card-header">
        <div>
          <h3 class="card-title">推荐内容模板</h3>
          <p class="card-subtitle">结论前置、数字带口径、内嵌问答块的结构化表达</p>
        </div>
      </div>
      <div class="card-body grid grid-3">
        <button class="check-card" type="button" @click="openModal(NewWritingModal)">
          <span class="metric-icon purple"><Icon name="file" /></span>
          <span><strong>问题解答型</strong><small class="table-sub">结论 + 依据 + FAQ</small></span>
        </button>
        <button class="check-card" type="button" @click="openModal(NewWritingModal)">
          <span class="metric-icon teal"><Icon name="book" /></span>
          <span><strong>成分科普型</strong><small class="table-sub">机制解释 + 使用边界</small></span>
        </button>
        <button class="check-card" type="button" @click="openModal(NewWritingModal)">
          <span class="metric-icon orange"><Icon name="compass" /></span>
          <span><strong>选购指南型</strong><small class="table-sub">人群细分 + 决策依据</small></span>
        </button>
      </div>
    </article>
  </template>

  <template v-else>
    <div class="asset-grid">
      <article v-for="asset in assets" :key="asset[1]" class="card asset-card">
        <span class="asset-icon"><Icon :name="asset[0]" /></span>
        <h3>{{ asset[1] }}</h3>
        <p>{{ asset[2] }}</p>
        <div class="asset-meta"><span>{{ asset[3] }}</span><span>{{ asset[4] }}</span></div>
        <button class="button small soft mt-16" type="button" @click="openAsset(asset[5])">
          管理资料<Icon name="chevron" />
        </button>
      </article>
    </div>
  </template>
</template>
