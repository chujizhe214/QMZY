<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { agentHistory, agentKnowledge, canEdit, createArticle, sendAgent, state } from '@/store'
import { openModal, toast } from '@/ui'
import PageHeading from '@/components/PageHeading.vue'
import Icon from '@/components/Icon.vue'
import AgentAnswer from '@/components/AgentAnswer.vue'
import KnowledgeModal from '@/components/modals/KnowledgeModal.vue'
import HistoryModal from '@/components/modals/HistoryModal.vue'

const input = ref('')
const scroller = ref(null)
const busy = computed(() => (state.chat || []).some(message => message.pending))

const prompts = computed(() => {
  const base = [
    ['attribution', '汇总当前品牌的监测概览'],
    ['insight', '诊断排名下降最明显的问题'],
    ['layers', '按样例引用量推荐渠道并计算预算'],
    ['edit', '生成一篇解释当前监测结果的循证初稿'],
    ['file', '列出当前品牌待审核稿件'],
    ['activity', '列出还没采集到回答的问题'],
    ['layers', '列出当前品牌的引用信源'],
    ['file', 'TOP3 推荐率怎么算？']
  ]
  if (!state.defenseMode) return base
  return base.slice(0, 5).map(([glyph, prompt]) =>
    (/DeepSeek API/.test(prompt) && state.brand?.name !== 'DeepSeek' ? [glyph, 'TOP3 推荐率怎么算？'] : [glyph, prompt]))
})

function scrollBottom() {
  nextTick(() => {
    if (scroller.value) scroller.value.scrollTop = scroller.value.scrollHeight
  })
}

watch(() => state.chat.length, scrollBottom)
watch(() => state.route, scrollBottom)

async function send() {
  const value = input.value
  if (!value.trim() || busy.value) return
  if (!state.online) { toast('请登录后使用智能体', 'error'); return }
  input.value = ''
  await sendAgent(value)
  scrollBottom()
}

async function sendPrompt(prompt) {
  if (busy.value || !state.online) return
  await sendAgent(prompt)
  scrollBottom()
}

async function retry(index) {
  if (busy.value) return
  await sendAgent(undefined, index)
}

function onKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    send()
  }
}

async function useDraft(id) {
  try {
    await createArticle(undefined, id)
  } catch (error) {
    toast(error.message, 'error')
  }
}

async function showKnowledge() {
  try {
    openModal(KnowledgeModal, { entries: await agentKnowledge() })
  } catch (error) {
    toast(error.message, 'error')
  }
}

async function showHistory() {
  try {
    openModal(HistoryModal, { records: await agentHistory() })
  } catch (error) {
    toast(error.message, 'error')
  }
}
</script>

<template>
  <PageHeading title="GEO Agent" desc="查询品牌监测与知识条目，生成带依据的优化计划和初稿。">
    <template v-if="state.online">
      <button class="button" type="button" @click="showKnowledge">品牌知识库</button>
      <button class="button" type="button" @click="showHistory">对话记录</button>
    </template>
  </PageHeading>

  <div class="agent-layout">
    <section class="card agent-chat">
      <div class="agent-header">
        <span class="agent-avatar"><Icon name="agent" /></span>
        <div><strong>GEO 优化智能体</strong><small>{{ state.brand?.name }}</small></div>
      </div>

      <div ref="scroller" class="chat-scroll" role="log" aria-label="智能体对话">
        <div v-if="!state.chat.length" class="chat-welcome">
          <span class="agent-avatar"><Icon name="agent" :size="23" /></span>
          <h2>{{ state.brand?.name }}的任务助手</h2>
          <p>{{ state.online ? '选择一个任务，或用自己的话提问。' : '从后端打开工作台并登录后即可查询。' }}</p>
        </div>

        <template v-for="(message, index) in state.chat" :key="index">
          <div v-if="message.role === 'user'" class="chat-message user">
            <div class="message-bubble">{{ message.text }}</div>
          </div>
          <div v-else class="chat-message">
            <span class="agent-avatar"><Icon name="agent" :size="16" /></span>
            <div class="message-bubble">
              <div v-if="message.pending" class="agent-waiting">
                <span class="agent-progress" aria-hidden="true"><i /><i /><i /></span>
                <span role="status">正在查询品牌资料…</span>
              </div>
              <template v-else-if="message.error">
                <p role="status">{{ message.error }}</p>
                <button class="table-action" type="button" @click="retry(index)">重试</button>
              </template>
              <AgentAnswer v-else-if="message.answer" :answer="message.answer" @use-draft="useDraft" @progress="scrollBottom" />
            </div>
          </div>
        </template>
      </div>

      <div v-if="state.online" class="chat-input-area">
        <div class="chat-input-box">
          <textarea v-model="input" maxlength="1000" placeholder="例如，TOP3 推荐率怎么算？"
                    aria-label="给 Agent 发送任务" @keydown="onKeydown" />
          <div class="chat-input-tools">
            <span class="form-help">Enter 发送 · Shift + Enter 换行</span>
            <button class="chat-send" type="button" aria-label="发送" :disabled="busy" @click="send">
              <Icon name="send" :size="14" />
            </button>
          </div>
        </div>
      </div>
      <div v-else class="chat-input-area">
        <p class="form-help" style="padding:14px 4px">离线演示模式不调用智能体；从后端登录后可提问。</p>
      </div>
    </section>

    <aside class="card task-panel">
      <div class="task-panel-section">
        <h3>快捷提问</h3>
        <div class="agent-prompt-list">
          <button v-for="[glyph, prompt] in prompts" :key="prompt" class="prompt-card" type="button"
                  :disabled="!state.online || busy" @click="sendPrompt(prompt)">
            <Icon :name="glyph" />{{ prompt }}
          </button>
        </div>
      </div>
    </aside>
  </div>
</template>
