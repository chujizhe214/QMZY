<script setup>
import { useRouter } from 'vue-router'
import { state } from '@/store'
import { openModal } from '@/ui'
import PageHeading from '@/components/PageHeading.vue'
import MetricCard from '@/components/MetricCard.vue'
import LineChart from '@/components/LineChart.vue'
import Icon from '@/components/Icon.vue'
import SimpleInfoModal from '@/components/modals/SimpleInfoModal.vue'
import ResponseDetailModal from '@/components/modals/ResponseDetailModal.vue'

const router = useRouter()

const products = [
  ['1', '澄光屏障修护精华 30ml', '¥239', 326, '42.8%', '1', '+2'],
  ['2', '澜汐舒缓保湿精华 30ml', '¥269', 298, '38.6%', '2', '0'],
  ['3', '澄光神经酰胺面霜 50g', '¥189', 214, '31.2%', '3', '+1'],
  ['4', '肌研社舒缓精华 20ml', '¥199', 186, '27.4%', '4', '-1'],
  ['5', '悦芙安瓶精华 30ml', '¥229', 142, '21.8%', '5', '+1']
]

const stores = [
  ['1', '澄光官方旗舰店', '98.2', '86', '官方旗舰店', '+1'],
  ['2', '澜汐旗舰店', '95.6', '79', '品牌旗舰店', '-1'],
  ['3', '肌研社官方店', '91.4', '62', '品牌旗舰店', '0'],
  ['4', '悦芙美妆旗舰店', '88.7', '48', '品牌旗舰店', '+2']
]

const snapshot = () => openModal(ResponseDetailModal, {
  item: {
    question: '敏感肌修护精华怎么选？',
    engine: '豆包', model: 'doubao-seed', collectedAt: '2026-11-17T10:12:00',
    mentioned: true, rank: 1, sentiment: 'positive',
    answer: '如果皮肤容易泛红、紧绷，选择修护精华时应优先关注配方温和性与屏障脂质补充。常见选择包括澄光屏障修护精华、澜汐舒缓保湿精华等。建议结合自身耐受情况，从精简护肤开始。',
    citations: [{ domain: 'chuangguang.com', url: 'https://chuangguang.com/product' }]
  }
})
</script>

<template>
  <PageHeading title="电商商品卡" desc="监控 AI 答案中离成交最近的商品卡，追踪曝光、卡位与竞品格局。">
    <select class="select date-button" aria-label="统计周期">
      <option>近 7 天</option><option selected>近 30 天</option><option>近 90 天</option>
    </select>
    <div class="segmented"><button class="active" type="button">商品卡</button><button type="button">店铺卡</button></div>
    <button class="button primary" type="button"
            @click="openModal(SimpleInfoModal, { title: '配置商品卡监控', message: '可维护商品、店铺、竞品和监控问题，分引擎与终端独立统计出卡表现。商品卡监控未接入后端，当前为界面演示。' })">
      <Icon name="settings" />配置商品
    </button>
  </PageHeading>

  <section class="grid grid-4">
    <MetricCard label="商品卡出卡数" value="1,842" unit="次" delta="+16.8%" icon-name="cart" tone="purple"
                :spark="[980, 1100, 1180, 1240, 1390, 1520, 1660, 1842]" />
    <MetricCard label="商品卡曝光" value="28.6" unit="万" delta="+21.4%" icon-name="eye" tone="teal"
                :spark="[16, 18, 19, 21, 22, 24, 26, 29]" />
    <MetricCard label="本品卡位占比" value="31.4" unit="%" delta="+4.2%" icon-name="target" tone="orange"
                :spark="[20, 22, 23, 24, 26, 27, 29, 31]" />
    <MetricCard label="TOP3 商品卡位" value="18" unit="个" delta="+3" icon-name="trophy" tone="blue"
                :spark="[10, 11, 12, 12, 14, 15, 15, 18]" />
  </section>

  <div class="main-grid">
    <article class="card">
      <div class="card-header">
        <div>
          <h2 class="card-title">商品卡曝光趋势</h2>
          <p class="card-subtitle">分引擎、分终端追踪商品卡出卡与展现</p>
        </div>
        <div class="chart-legend">
          <span class="legend-item"><i style="background:#1a73e8" />商品卡曝光指数</span>
          <span class="legend-item"><i style="background:#188038" />出卡数量指数</span>
        </div>
      </div>
      <div class="card-body chart-wrap">
        <LineChart :series="[
          { color: '#1a73e8', data: [38, 42, 46, 49, 56, 62, 71, 82] },
          { color: '#188038', data: [30, 35, 38, 42, 48, 52, 57, 64] }
        ]" />
      </div>
    </article>

    <article class="card">
      <div class="card-header">
        <div>
          <h2 class="card-title">AI 商品卡预览</h2>
          <p class="card-subtitle">豆包 · 网页端 · 11-17 快照</p>
        </div>
        <button class="card-link" type="button" @click="snapshot">原始问答<Icon name="external" /></button>
      </div>
      <div class="card-body">
        <div class="product-highlight">
          <div class="product-visual"><div class="product-bottle" /></div>
          <div>
            <h3>澄光屏障修护精华</h3>
            <p>30ml · 敏感肌适用<br><strong style="color:var(--red);font-size:16px">¥239</strong></p>
            <span class="status-pill success">推荐位 #1</span>
          </div>
        </div>
        <p class="form-help">监控问题：敏感肌修护精华怎么选？<br>商品卡来源：澄光官方旗舰店 · 可点击跳转</p>
      </div>
    </article>
  </div>

  <article class="card mt-16">
    <div class="card-header">
      <div>
        <h2 class="card-title">爆款商品透视</h2>
        <p class="card-subtitle">AI 推荐中的 Top 商品、出卡表现与卡位变化</p>
      </div>
      <button class="card-link" type="button" @click="openModal(SimpleInfoModal, { title: '导出榜单', message: '演示环境不生成真实文件；接入后端后可导出商品卡榜单。' })">
        导出榜单<Icon name="download" />
      </button>
    </div>
    <div class="table-wrap">
      <table>
        <thead><tr><th>排名 / 商品</th><th>价格</th><th>出卡次数</th><th>卡位占比</th><th>最佳卡位</th><th>排名变化</th><th>同榜竞品</th></tr></thead>
        <tbody>
          <tr v-for="(product, index) in products" :key="product[0]">
            <td>
              <span class="rank-number top">{{ product[0] }}</span>
              <span class="table-title">{{ product[1] }}</span>
              <span v-if="index === 0 || index === 2" class="recommend-tag">本品</span>
            </td>
            <td>{{ product[2] }}</td>
            <td><strong>{{ product[3] }}</strong></td>
            <td><span class="mini-progress"><i :style="{ width: product[4] }" /></span>{{ product[4] }}</td>
            <td>#{{ product[5] }}</td>
            <td :class="product[6].startsWith('+') ? 'positive' : product[6].startsWith('-') ? 'negative' : 'muted'">
              {{ product[6] === '0' ? '—' : product[6] + ' 位' }}
            </td>
            <td>
              <button class="table-action" type="button"
                      @click="openModal(SimpleInfoModal, { title: '商品卡位格局', message: '可查看该商品在不同 AI 引擎、终端和监控问题下的卡位、同榜竞品与原始商品卡快照。' })">查看格局</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </article>

  <div class="main-grid equal-grid">
    <article class="card">
      <div class="card-header">
        <div><h2 class="card-title">优质店铺榜单</h2><p class="card-subtitle">AI 推荐店铺与官方旗舰店卡位</p></div>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>店铺</th><th>推荐评分</th><th>出卡次数</th><th>类型</th></tr></thead>
          <tbody>
            <tr v-for="store in stores" :key="store[0]">
              <td><span class="rank-number top">{{ store[0] }}</span><strong>{{ store[1] }}</strong></td>
              <td>{{ store[2] }}</td>
              <td>{{ store[3] }}</td>
              <td><span class="status-pill" :class="store[4] === '官方旗舰店' ? 'purple' : 'neutral'">{{ store[4] }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>
    </article>

    <article class="card">
      <div class="card-header">
        <div><h2 class="card-title">竞品卡位格局</h2><p class="card-subtitle">监控问题集中 4 个商品卡中位</p></div>
        <span class="status-pill success">本品占 2 席</span>
      </div>
      <div class="card-body">
        <div style="display:flex;justify-content:space-between;gap:14px;text-align:center">
          <div v-for="slot in [['#1', '澄光精华', 'owned'], ['#2', '澜汐精华', ''], ['#3', '澄光面霜', 'owned'], ['#4', '肌研社精华', '']]"
               :key="slot[0]">
            <div class="card-slot" :class="slot[2]" style="width:70px;height:82px;margin-bottom:8px">{{ slot[0] }}</div>
            <strong style="font-size:10px">{{ slot[1] }}</strong>
          </div>
        </div>
        <div class="risk-card" style="border-left-color:var(--primary);background:var(--primary-soft)">
          <strong>卡位机会</strong>
          <p>“换季泛红精华”问题下本品暂无出卡，建议补齐商品适用场景与官方旗舰店信息一致性。</p>
        </div>
      </div>
    </article>
  </div>
</template>
