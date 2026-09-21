<template>
  <div class="page-container agent">
    <el-card class="card" shadow="never">
      <template #header>
        <div class="head">
          <span><el-icon><MagicStick /></el-icon> AI 发帖润色助手</span>
          <el-button link :icon="Delete" @click="onClear">清空对话</el-button>
        </div>
      </template>

      <!-- 消息区 -->
      <div ref="scrollRef" class="messages">
        <!-- 空状态引导 -->
        <div v-if="!messages.length" class="welcome">
          <div class="welcome-title">你好，我是吉智论坛的发帖润色助手 👋</div>
          <div class="welcome-sub">
            把你的想法或草稿发给我，我会帮你<b>润色纠错、拟标题、选板块、调语气</b>，
            打磨满意后一键带到发帖页。下面这些快捷指令可以直接点：
          </div>
        </div>

        <div
          v-for="(m, i) in messages"
          :key="i"
          class="msg"
          :class="[m.role, { error: m.error }]"
        >
          <div class="bubble">{{ m.content }}</div>
        </div>

        <div v-if="loading" class="msg assistant">
          <div class="bubble typing">正在思考…</div>
        </div>
      </div>

      <!-- 草稿预览卡片 -->
      <div v-if="previewDraft" class="preview">
        <div class="preview-head">
          <el-icon><Document /></el-icon>
          <span>草稿预览</span>
          <el-tag v-if="previewDraft.categoryName" size="small" type="info">{{ previewDraft.categoryName }}</el-tag>
        </div>
        <div class="preview-title">{{ previewDraft.title || '（无标题）' }}</div>
        <div class="preview-body">{{ previewDraft.content }}</div>
        <div class="preview-actions">
          <el-button type="success" :icon="Promotion" @click="goPost">用此草稿去发帖</el-button>
          <el-button @click="keepEditing">继续改</el-button>
        </div>
      </div>

      <!-- 快捷指令 -->
      <div class="chips">
        <el-button
          v-for="c in chips"
          :key="c.label"
          size="small"
          round
          plain
          :disabled="loading"
          @click="useChip(c.text)"
        >
          {{ c.label }}
        </el-button>
      </div>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input
          ref="inputRef"
          v-model="inputText"
          type="textarea"
          :rows="2"
          resize="none"
          placeholder="输入内容，或让 Agent 帮你润色…（Enter 发送，Shift+Enter 换行）"
          :disabled="loading"
          @keydown.enter.exact.prevent="send()"
        />
        <el-button type="primary" :loading="loading" :icon="Position" class="send" @click="send()">
          发送
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { MagicStick, Delete, Document, Promotion, Position } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { chat } from '@/api/agent'
import { useDraftStore } from '@/stores/draft'

const router = useRouter()
const draftStore = useDraftStore()

const messages = ref([]) // { role, content, draft?, error? }
const inputText = ref('')
const loading = ref(false)
const previewDraft = ref(null) // 最近一次成稿的草稿 { title, content, categoryName }
const scrollRef = ref(null)
const inputRef = ref(null)

const chips = [
  { label: '帮我润色', text: '帮我润色优化下面这段文案，修正语病、让它更通顺有条理：\n' },
  { label: '想个标题', text: '请根据下面的内容帮我想一个吸引人的帖子标题：\n' },
  { label: '更活泼一点', text: '把上面的文案改得更活泼、轻松一些：' },
  { label: '精简一些', text: '把上面的文案精简压缩，保留重点：' }
]

function scrollToBottom() {
  nextTick(() => {
    const el = scrollRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

async function send(preset) {
  const content = (preset ?? inputText.value).trim()
  if (!content) {
    ElMessage.warning('请先输入内容')
    return
  }
  if (loading.value) return

  messages.value.push({ role: 'user', content })
  inputText.value = ''
  loading.value = true
  scrollToBottom()

  try {
    const payload = messages.value
      .filter((m) => !m.error)
      .map((m) => ({ role: m.role, content: m.content }))
    const resp = await chat({ messages: payload })
    const reply = resp?.message || '（暂无回复）'
    messages.value.push({ role: 'assistant', content: reply, draft: resp?.draft || null })
    // 只要模型给出新草稿就更新预览；返回 null 时保留上一版，不打断用户
    if (resp?.draft) previewDraft.value = resp.draft
  } catch (e) {
    messages.value.push({
      role: 'assistant',
      content: '抱歉，出错了：' + (e?.message || '请稍后重试'),
      error: true
    })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

function useChip(text) {
  inputText.value = text
  nextTick(() => inputRef.value?.focus?.())
}

function goPost() {
  if (!previewDraft.value) return
  draftStore.setDraft(previewDraft.value)
  router.push('/create')
}

function keepEditing() {
  previewDraft.value = null
  ElMessage.info('好，继续告诉我你想怎么改')
}

function onClear() {
  messages.value = []
  previewDraft.value = null
  inputText.value = ''
}
</script>

<style scoped>
.agent {
  max-width: 820px;
  margin: 0 auto;
}
.card {
  border-radius: 10px;
  display: flex;
  flex-direction: column;
}
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}
.messages {
  height: 46vh;
  min-height: 260px;
  overflow-y: auto;
  padding: 4px 2px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.welcome {
  margin: auto;
  text-align: center;
  color: var(--el-text-color-regular);
  max-width: 520px;
  line-height: 1.8;
}
.welcome-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
}
.welcome-sub b {
  color: var(--el-color-primary);
}
.msg {
  display: flex;
}
.msg.user {
  justify-content: flex-end;
}
.msg.assistant {
  justify-content: flex-start;
}
.bubble {
  max-width: 78%;
  padding: 10px 14px;
  border-radius: 12px;
  white-space: pre-wrap;
  line-height: 1.7;
  font-size: 14px;
  word-break: break-word;
}
.msg.user .bubble {
  background: var(--el-color-primary);
  color: #fff;
  border-bottom-right-radius: 4px;
}
.msg.assistant .bubble {
  background: var(--el-fill-color-light);
  border-bottom-left-radius: 4px;
}
.msg.error .bubble {
  background: var(--el-color-danger-light-9);
  color: var(--el-color-danger);
}
.typing {
  color: var(--el-text-color-secondary);
  font-style: italic;
}
.preview {
  margin-top: 12px;
  border: 1px solid var(--el-color-success-light-5);
  background: var(--el-color-success-light-9);
  border-radius: 10px;
  padding: 14px;
}
.preview-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  margin-bottom: 8px;
}
.preview-title {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 6px;
}
.preview-body {
  white-space: pre-wrap;
  line-height: 1.7;
  font-size: 14px;
  max-height: 200px;
  overflow-y: auto;
  color: var(--el-text-color-primary);
}
.preview-actions {
  margin-top: 12px;
  display: flex;
  gap: 10px;
}
.chips {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.input-area {
  margin-top: 10px;
  display: flex;
  align-items: flex-end;
  gap: 10px;
}
.send {
  flex-shrink: 0;
}
</style>
