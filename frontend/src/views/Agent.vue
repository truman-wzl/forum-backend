<template>
  <div class="page-container agent">
    <el-card class="card">
      <template #header>
        <span><el-icon><MagicStick /></el-icon> AI 智能体</span>
      </template>

      <el-tabs v-model="tab">
        <!-- 智能摘要 -->
        <el-tab-pane label="智能摘要" name="summary">
          <el-input v-model="summaryText" type="textarea" :rows="6" placeholder="粘贴一段长文本，让 AI 生成摘要…" />
          <el-button type="primary" :loading="loading" class="go" @click="runSummary">生成摘要</el-button>
        </el-tab-pane>

        <!-- 发帖助手 -->
        <el-tab-pane label="发帖助手" name="assist">
          <el-input v-model="assistKeywords" type="textarea" :rows="4" placeholder="输入关键词 / 想法，让 AI 帮你写帖子…" />
          <el-select v-model="assistCategory" placeholder="选择分类（可选）" clearable style="width: 200px; margin-top: 10px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.name" />
          </el-select>
          <el-button type="primary" :loading="loading" class="go" @click="runAssist">生成帖子</el-button>
        </el-tab-pane>

        <!-- 客服导览 -->
        <el-tab-pane label="客服导览" name="guide">
          <el-input v-model="guideQuestion" placeholder="有问题？问问论坛客服导览…" @keyup.enter="runGuide" />
          <el-button type="primary" :loading="loading" class="go" @click="runGuide">提问</el-button>
        </el-tab-pane>
      </el-tabs>

      <el-divider v-if="result || loading" />
      <div v-loading="loading" class="result">
        <div v-if="result" class="result-text">{{ result }}</div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { MagicStick } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { summarize, assist, guide } from '@/api/agent'
import { listCategories } from '@/api/post'

const tab = ref('summary')
const loading = ref(false)
const result = ref('')

const summaryText = ref('')
const assistKeywords = ref('')
const assistCategory = ref('')
const guideQuestion = ref('')
const categories = ref([])

async function run(fn) {
  loading.value = true
  result.value = ''
  try {
    result.value = await fn()
  } finally {
    loading.value = false
  }
}

function runSummary() {
  if (!summaryText.value.trim()) return ElMessage.warning('请输入待摘要内容')
  return run(() => summarize({ content: summaryText.value }))
}
function runAssist() {
  if (!assistKeywords.value.trim()) return ElMessage.warning('请输入关键词')
  return run(() => assist({ keywords: assistKeywords.value, categoryName: assistCategory.value }))
}
function runGuide() {
  if (!guideQuestion.value.trim()) return ElMessage.warning('请输入问题')
  return run(() => guide({ question: guideQuestion.value }))
}

onMounted(async () => {
  categories.value = await listCategories()
})
</script>

<style scoped>
.agent {
  max-width: 820px;
  margin: 0 auto;
}
.card {
  border-radius: 10px;
}
.go {
  margin-top: 12px;
}
.result {
  min-height: 40px;
}
.result-text {
  white-space: pre-wrap;
  line-height: 1.8;
  background: var(--el-fill-color-light);
  padding: 14px;
  border-radius: 8px;
  font-size: 14px;
}
</style>
