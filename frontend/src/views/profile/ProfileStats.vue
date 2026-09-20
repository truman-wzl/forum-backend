<template>
  <div class="stats-page">
    <!-- 筛选控制 -->
    <el-card class="ctrl-card" shadow="never">
      <div class="ctrl-row">
        <span class="ctrl-label">范围</span>
        <el-radio-group v-model="scope" @change="refresh">
          <el-radio-button value="site">全站榜</el-radio-button>
          <el-radio-button value="mine">我的榜</el-radio-button>
        </el-radio-group>
      </div>
      <div class="ctrl-row">
        <span class="ctrl-label">时间</span>
        <el-radio-group v-model="timeWindow" @change="refresh">
          <el-radio-button value="all">累计</el-radio-button>
          <el-radio-button value="day">日榜</el-radio-button>
          <el-radio-button value="week">周榜</el-radio-button>
        </el-radio-group>
      </div>
      <div class="ctrl-row">
        <span class="ctrl-label">维度</span>
        <el-radio-group v-model="dimension" @change="refresh">
          <el-radio-button value="heat">热度</el-radio-button>
          <el-radio-button value="like">点赞</el-radio-button>
          <el-radio-button value="comment">评论</el-radio-button>
        </el-radio-group>
        <el-button class="refresh-btn" :icon="Refresh" :loading="loading" circle @click="refresh" />
        <span class="hint">每 30 秒自动刷新 · {{ updatedAt }}</span>
      </div>
    </el-card>

    <!-- 我的数据概览 -->
    <div class="overview">
      <div class="ov-item">
        <div class="ov-num">{{ mySummary.postCount }}</div>
        <div class="ov-label">我的帖子</div>
      </div>
      <div class="ov-item">
        <div class="ov-num">{{ mySummary.totalLikes }}</div>
        <div class="ov-label">累计获赞</div>
      </div>
      <div class="ov-item">
        <div class="ov-num">{{ mySummary.totalComments }}</div>
        <div class="ov-label">累计评论</div>
      </div>
      <div class="ov-item">
        <div class="ov-num">{{ mySummary.bestRank ? '第 ' + mySummary.bestRank + ' 名' : '—' }}</div>
        <div class="ov-label">全站最佳排名</div>
      </div>
    </div>

    <!-- 图表 -->
    <el-card class="chart-card" shadow="never">
      <div class="chart-title">
        {{ scopeText }} · {{ windowText }} · {{ dimensionText }} TOP {{ ranking.length }}
      </div>
      <div v-show="ranking.length" ref="chartRef" class="chart" />
      <el-empty v-if="!loading && !ranking.length" description="该时间段还没有数据上榜~" />
    </el-card>

    <!-- 榜单列表 -->
    <el-card v-if="ranking.length" class="board-card" shadow="never">
      <div
        v-for="(r, i) in ranking"
        :key="r.postId"
        class="board-row"
        :class="{ mine: r.mine }"
        @click="$router.push(`/posts/${r.postId}`)"
      >
        <span class="rank" :class="rankClass(i)">{{ i < 3 ? medal(i) : i + 1 }}</span>
        <el-avatar :size="26" :src="r.authorAvatar">{{ r.authorNickname?.[0] }}</el-avatar>
        <span class="board-title">{{ r.title }}</span>
        <span class="board-author">{{ r.authorNickname }}</span>
        <span class="board-score">
          <el-tag v-if="r.mine" size="small" type="warning" effect="dark">我</el-tag>
          {{ dimensionText }} {{ r.score }}
          <span class="sub">(赞{{ r.likeScore }} / 评{{ r.commentScore }})</span>
        </span>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref, computed, watch } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { getRanking } from '@/api/stats'
import { useThemeStore } from '@/stores/theme'

const theme = useThemeStore()

const scope = ref('site')
const timeWindow = ref('all')
const dimension = ref('heat')
const loading = ref(false)
const ranking = ref([])
const updatedAt = ref('')
const mySummary = ref({ postCount: 0, totalLikes: 0, totalComments: 0, bestRank: 0 })

const chartRef = ref(null)
let chart = null
let timer = null

const scopeText = computed(() => (scope.value === 'mine' ? '我的榜' : '全站榜'))
const windowText = computed(() => ({ all: '累计', day: '日榜', week: '周榜' }[timeWindow.value]))
const dimensionText = computed(() => ({ heat: '热度', like: '点赞', comment: '评论' }[dimension.value]))

function medal(i) {
  return ['🥇', '🥈', '🥉'][i]
}
function rankClass(i) {
  return i === 0 ? 'r1' : i === 1 ? 'r2' : i === 2 ? 'r3' : ''
}
function short(t, n = 12) {
  return t && t.length > n ? t.slice(0, n) + '…' : t
}

async function refresh() {
  loading.value = true
  try {
    const list = await getRanking({
      scope: scope.value, window: timeWindow.value, dimension: dimension.value, limit: 10
    })
    ranking.value = list
    await loadSummary()
    updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    await nextTick()
    renderChart()
  } finally {
    loading.value = false
  }
}

// 顶部概览永远展示“我”的数据，与当前榜单 scope 无关
async function loadSummary() {
  const mineAll = await getRanking({ scope: 'mine', window: 'all', dimension: 'heat', limit: 1000 })
  mySummary.value.postCount = mineAll.length
  mySummary.value.totalLikes = mineAll.reduce((s, r) => s + r.likeScore, 0)
  mySummary.value.totalComments = mineAll.reduce((s, r) => s + r.commentScore, 0)
  const siteAll = await getRanking({ scope: 'site', window: 'all', dimension: 'heat', limit: 1000 })
  const idx = siteAll.findIndex((r) => r.mine)
  mySummary.value.bestRank = idx >= 0 ? idx + 1 : 0
}

function renderChart() {
  if (!chart && chartRef.value) {
    chart = echarts.init(chartRef.value)
  }
  if (!chart) return
  if (!ranking.value.length) {
    chart.clear()
    return
  }
  const dark = theme.dark
  const axisColor = dark ? '#c9c9c9' : '#606266'
  const splitColor = dark ? '#3a3a3a' : '#ebeef5'
  const baseColor = dark ? '#5b8ff9' : '#409eff'
  const mineColor = '#e6a23c'

  // 横向柱状：从上到下，需反转使第一名在顶部
  const names = ranking.value.map((r) => short(r.title)).reverse()
  const rows = [...ranking.value].reverse()
  const data = rows.map((r) => ({
    value: r.score,
    itemStyle: { color: r.mine ? mineColor : baseColor, borderRadius: [0, 4, 4, 0] }
  }))

  chart.setOption({
    grid: { left: 8, right: 40, top: 10, bottom: 10, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params) => {
        const p = params[0]
        const row = rows[p.dataIndex]
        return `${row.title}<br/>作者：${row.authorNickname}<br/>${dimensionText.value}：${row.score}`
          + `<br/>点赞 ${row.likeScore} · 评论 ${row.commentScore}`
      }
    },
    xAxis: {
      type: 'value',
      axisLabel: { color: axisColor },
      splitLine: { lineStyle: { color: splitColor } }
    },
    yAxis: {
      type: 'category',
      data: names,
      axisLabel: { color: axisColor },
      axisLine: { lineStyle: { color: splitColor } }
    },
    series: [
      {
        type: 'bar',
        data,
        barWidth: '55%',
        label: { show: true, position: 'right', color: axisColor }
      }
    ]
  })
}

function handleResize() {
  chart && chart.resize()
}

watch(() => theme.dark, () => renderChart())

onMounted(async () => {
  await refresh()
  timer = setInterval(refresh, 30000)
  globalThis.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  globalThis.removeEventListener('resize', handleResize)
  if (chart) {
    chart.dispose()
    chart = null
  }
})
</script>

<style scoped>
.stats-page {
  max-width: 900px;
  margin: 0 auto;
}
.ctrl-card {
  border-radius: 12px;
  margin-bottom: 16px;
}
.ctrl-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}
.ctrl-row:last-child {
  margin-bottom: 0;
}
.ctrl-label {
  width: 32px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
.refresh-btn {
  margin-left: auto;
}
.hint {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.overview {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.ov-item {
  flex: 1;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 16px;
  text-align: center;
}
.ov-num {
  font-size: 24px;
  font-weight: 700;
  color: var(--el-color-primary);
}
.ov-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}
.chart-card {
  border-radius: 12px;
  margin-bottom: 16px;
}
.chart-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 8px;
}
.chart {
  width: 100%;
  height: 320px;
}
.board-card {
  border-radius: 12px;
}
.board-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 8px;
  border-radius: 8px;
  cursor: pointer;
}
.board-row:hover {
  background: var(--el-fill-color-light);
}
.board-row.mine {
  background: var(--el-color-warning-light-9);
}
.rank {
  width: 26px;
  text-align: center;
  font-weight: 700;
  font-size: 15px;
  color: var(--el-text-color-secondary);
}
.rank.r1 { color: #e6a23c; }
.rank.r2 { color: #909399; }
.rank.r3 { color: #b8741a; }
.board-title {
  flex: 1;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.board-author {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.board-score {
  font-size: 13px;
  color: var(--el-text-color-regular);
  display: flex;
  align-items: center;
  gap: 4px;
}
.board-score .sub {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
