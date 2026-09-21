<template>
  <div class="page-container">
    <div class="toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索吧名称 / 简介…"
        clearable
        class="search-input"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #append>
          <el-button :icon="Search" @click="reload" />
        </template>
      </el-input>
      <el-button type="primary" :icon="Plus" @click="openCreate">创建吧</el-button>
    </div>

    <div v-loading="loading" class="grid">
      <el-empty v-if="!loading && !groups.length" description="还没有吧，来创建第一个吧~" />

      <el-card
        v-for="g in groups"
        :key="g.id"
        class="group-card"
        shadow="hover"
        @click="goGroup(g.id)"
      >
        <div class="g-head">
          <el-avatar :size="44" :src="g.avatarUrl">{{ g.name?.[0] }}</el-avatar>
          <div class="g-title-box">
            <div class="g-name">{{ g.name }}</div>
            <div class="g-desc">{{ g.description || '这个吧还没有简介' }}</div>
          </div>
        </div>
        <div class="g-meta">
          <span><el-icon><User /></el-icon> {{ g.memberCount }} 吧友</span>
          <span><el-icon><Grid /></el-icon> {{ g.boardCount }} 板块</span>
          <span class="g-owner">吧主：{{ g.ownerNickname }}</span>
        </div>
        <div class="g-actions" @click.stop>
          <el-button
            v-if="g.myRole === 'OWNER'"
            size="small"
            type="warning"
            plain
            @click="goGroup(g.id)"
          >
            我的吧
          </el-button>
          <el-button
            v-else-if="g.joined"
            size="small"
            disabled
            :icon="Check"
          >
            已加入
          </el-button>
          <el-button v-else size="small" type="primary" :loading="joining === g.id" @click="onJoin(g)">
            加入
          </el-button>
        </div>
      </el-card>
    </div>

    <el-pagination
      v-if="total > size"
      class="pager"
      layout="prev, pager, next"
      :total="total"
      :page-size="size"
      :current-page="page"
      @current-change="onPage"
    />

    <!-- 创建吧对话框 -->
    <el-dialog v-model="createDialog" title="创建吧" width="520px">
      <el-form :model="createForm" :rules="createRules" ref="createFormRef" label-position="top">
        <el-form-item label="吧名" prop="name">
          <el-input v-model="createForm.name" placeholder="例如：吉大美食吧" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="吧简介" prop="description">
          <el-input
            v-model="createForm.description"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="一句话介绍这个吧（可选）"
          />
        </el-form-item>
        <el-form-item label="初始板块（最多 5 个，留空自动生成「闲聊」）">
          <div class="board-editor">
            <el-tag
              v-for="(b, i) in createForm.boardNames"
              :key="i"
              closable
              @close="createForm.boardNames.splice(i, 1)"
            >
              {{ b }}
            </el-tag>
            <el-input
              v-if="boardInputVisible && createForm.boardNames.length < 5"
              ref="boardInputRef"
              v-model="boardInput"
              size="small"
              style="width: 120px"
              @keyup.enter="confirmBoard"
              @blur="confirmBoard"
            />
            <el-button
              v-else-if="createForm.boardNames.length < 5"
              size="small"
              :icon="Plus"
              @click="showBoardInput"
            >
              板块
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="onCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Plus, User, Grid, Check } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { listGroups, createGroup, joinGroup } from '@/api/group'

const router = useRouter()

const groups = ref([])
const loading = ref(false)
const keyword = ref('')
const page = ref(1)
const size = ref(12)
const total = ref(0)
const joining = ref(null)

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    const data = await listGroups(params) // IPage<Group>
    groups.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}

function onPage(p) {
  page.value = p
  load()
}

function goGroup(id) {
  router.push(`/groups/${id}`)
}

async function onJoin(g) {
  joining.value = g.id
  try {
    await joinGroup(g.id)
    ElMessage.success(`已加入「${g.name}」`)
    g.joined = true
    g.memberCount += 1
  } finally {
    joining.value = null
  }
}

// ===== 创建吧 =====
const createDialog = ref(false)
const creating = ref(false)
const createFormRef = ref()
const createForm = reactive({ name: '', description: '', boardNames: [] })
const createRules = {
  name: [{ required: true, message: '请输入吧名', trigger: 'blur' }]
}

const boardInputVisible = ref(false)
const boardInput = ref('')
const boardInputRef = ref()

function openCreate() {
  createForm.name = ''
  createForm.description = ''
  createForm.boardNames = []
  boardInputVisible.value = false
  createDialog.value = true
}

function showBoardInput() {
  boardInputVisible.value = true
  nextTick(() => boardInputRef.value?.focus())
}

function confirmBoard() {
  const name = boardInput.value.trim()
  if (name && !createForm.boardNames.includes(name) && createForm.boardNames.length < 5) {
    createForm.boardNames.push(name)
  }
  boardInputVisible.value = false
  boardInput.value = ''
}

async function onCreate() {
  await createFormRef.value.validate()
  creating.value = true
  try {
    const group = await createGroup({ ...createForm })
    ElMessage.success(`「${group.name}」创建成功，你是吧主！`)
    createDialog.value = false
    router.push(`/groups/${group.id}`)
  } finally {
    creating.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.search-input {
  max-width: 420px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 14px;
  min-height: 200px;
}
.group-card {
  border-radius: 10px;
  cursor: pointer;
}
.g-head {
  display: flex;
  gap: 12px;
  margin-bottom: 10px;
}
.g-title-box {
  min-width: 0;
}
.g-name {
  font-size: 16px;
  font-weight: 600;
}
.g-desc {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.g-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 10px;
}
.g-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}
.g-owner {
  margin-left: auto;
}
.g-actions {
  text-align: right;
}
.board-editor {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.pager {
  margin-top: 16px;
  justify-content: center;
}
</style>
