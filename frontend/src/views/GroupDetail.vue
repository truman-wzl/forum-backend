<template>
  <div v-loading="loading" class="page-container">
    <template v-if="group">
      <!-- 吧头 -->
      <el-card class="g-header" shadow="never">
        <div class="gh-main">
          <el-avatar :size="64" :src="group.avatarUrl">{{ group.name?.[0] }}</el-avatar>
          <div class="gh-info">
            <div class="gh-name">
              {{ group.name }}
              <el-tag v-if="group.myRole === 'OWNER'" size="small" type="danger" effect="plain">吧主</el-tag>
              <el-tag v-else-if="group.myRole === 'MOD'" size="small" type="warning" effect="plain">小吧主</el-tag>
            </div>
            <div class="gh-desc">{{ group.description || '这个吧还没有简介' }}</div>
            <div class="gh-meta">
              <span><el-icon><User /></el-icon> {{ group.memberCount }} 吧友</span>
              <span><el-icon><Grid /></el-icon> {{ boards.length }} 板块</span>
              <span>吧主：{{ group.ownerNickname }}</span>
            </div>
          </div>
          <div class="gh-actions">
            <el-button v-if="!group.joined" type="primary" @click="onJoin">加入吧</el-button>
            <template v-else>
              <el-button type="success" plain disabled>已加入</el-button>
              <el-button v-if="group.myRole !== 'OWNER'" @click="onQuit">退出</el-button>
            </template>
            <el-button :icon="EditPen" @click="goPost">发帖</el-button>
            <el-dropdown v-if="isMod" trigger="click">
              <el-button :icon="Setting">管理</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item :icon="UserFilled" @click="openMembers">成员管理</el-dropdown-item>
                  <el-dropdown-item :icon="Grid" @click="openBoards">板块管理</el-dropdown-item>
                  <template v-if="group.myRole === 'OWNER'">
                    <el-dropdown-item :icon="EditPen" @click="openEdit">编辑资料</el-dropdown-item>
                    <el-dropdown-item divided :icon="Delete" @click="onDismiss">解散本吧</el-dropdown-item>
                  </template>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-card>

      <!-- 板块筛选 -->
      <div class="filter">
        <el-radio-group v-model="boardId" @change="reloadPosts">
          <el-radio-button :value="0">全部</el-radio-button>
          <el-radio-button v-for="b in boards" :key="b.id" :value="b.id">{{ b.name }}</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 吧内帖子 -->
      <div v-loading="postsLoading" class="post-list">
        <el-empty v-if="!postsLoading && !posts.length" description="吧里还没有帖子，发第一帖点燃它~" />
        <el-card
          v-for="p in posts"
          :key="p.id"
          class="post-card"
          shadow="hover"
          @click="goDetail(p.id)"
        >
          <div class="post-title">
            {{ p.title }}
            <el-tag v-if="p.imageUrl" size="small" type="success" effect="plain">图</el-tag>
            <el-tag v-if="p.videoUrl" size="small" type="warning" effect="plain">视</el-tag>
          </div>
          <div class="post-summary">{{ summarize(p.content) }}</div>
          <div class="post-meta">
            <el-tag size="small" type="info">{{ p.boardName || '未知板块' }}</el-tag>
            <span class="author" @click.stop="goUser(p.authorId)">
              <el-avatar :size="20" :src="p.authorAvatar">{{ p.authorNickname?.[0] }}</el-avatar>
              {{ p.authorNickname }}
            </span>
            <span class="text-muted">{{ fmt(p.createdAt) }}</span>
            <span class="stats">
              <span><el-icon><Star /></el-icon> {{ p.likeCount }}</span>
              <span><el-icon><ChatLineSquare /></el-icon> {{ p.commentCount }}</span>
            </span>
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
    </template>

    <!-- 成员管理 -->
    <el-dialog v-model="membersDialog" title="成员管理" width="560px">
      <div v-loading="membersLoading" class="member-list">
        <div v-for="m in members" :key="m.id" class="member">
          <el-avatar :size="32" :src="m.userAvatar">{{ m.userNickname?.[0] }}</el-avatar>
          <span class="m-name">{{ m.userNickname }}</span>
          <el-tag size="small" :type="roleTagType(m.role)">{{ roleName(m.role) }}</el-tag>
          <span class="m-ops">
            <template v-if="canOperate(m)">
              <el-button
                v-if="group?.myRole === 'OWNER' && m.role !== 'OWNER'"
                link
                type="primary"
                size="small"
                @click="onSetRole(m, m.role === 'MOD' ? 'MEMBER' : 'MOD')"
              >
                {{ m.role === 'MOD' ? '撤销小吧主' : '任命小吧主' }}
              </el-button>
              <el-button
                v-if="m.role !== 'OWNER'"
                link
                type="danger"
                size="small"
                @click="onRemoveMember(m)"
              >
                移除
              </el-button>
            </template>
          </span>
        </div>
      </div>
      <el-pagination
        v-if="membersTotal > membersSize"
        layout="prev, pager, next"
        small
        :total="membersTotal"
        :page-size="membersSize"
        :current-page="membersPage"
        @current-change="onMembersPage"
      />
    </el-dialog>

    <!-- 板块管理 -->
    <el-dialog v-model="boardsDialog" title="板块管理" width="480px">
      <div class="board-add">
        <el-input v-model="newBoardName" placeholder="新板块名" maxlength="50" @keyup.enter="onAddBoard" />
        <el-button type="primary" :icon="Plus" :loading="boardSaving" @click="onAddBoard">添加</el-button>
      </div>
      <div v-for="b in boards" :key="b.id" class="board-row">
        <template v-if="renamingId === b.id">
          <el-input v-model="renamingName" size="small" maxlength="50" @keyup.enter="onConfirmRename(b)" />
          <el-button link type="primary" size="small" @click="onConfirmRename(b)">确定</el-button>
          <el-button link size="small" @click="renamingId = null">取消</el-button>
        </template>
        <template v-else>
          <span class="board-name">{{ b.name }}</span>
          <span class="board-ops">
            <el-button link type="primary" size="small" @click="startRename(b)">重命名</el-button>
            <el-button link type="danger" size="small" @click="onDeleteBoard(b)">删除</el-button>
          </span>
        </template>
      </div>
    </el-dialog>

    <!-- 编辑资料（吧主） -->
    <el-dialog v-model="editDialog" title="编辑吧资料" width="480px">
      <el-form :model="editForm" label-position="top">
        <el-form-item label="吧名">
          <el-input v-model="editForm.name" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="吧简介">
          <el-input v-model="editForm.description" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="吧头像">
          <div class="avatar-edit">
            <el-avatar :size="48" :src="editForm.avatarUrl">{{ editForm.name?.[0] }}</el-avatar>
            <el-upload :show-file-list="false" accept="image/*" :http-request="onUploadGroupAvatar">
              <el-button size="small" :loading="avatarUploading">上传头像</el-button>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSaveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  User, UserFilled, Grid, Star, ChatLineSquare, EditPen, Setting, Delete, Plus
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getGroup, joinGroup, quitGroup, dismissGroup, updateGroup,
  listMembers, setMemberRole, removeMember, addBoard, renameBoard, deleteBoard
} from '@/api/group'
import { listPosts, uploadMedia } from '@/api/post'

const route = useRoute()
const router = useRouter()

const group = ref(null)
const boards = ref([])
const loading = ref(false)

const isMod = computed(() => group.value?.myRole === 'OWNER' || group.value?.myRole === 'MOD')

function summarize(text) {
  if (!text) return ''
  return text.length > 80 ? text.slice(0, 80) + '…' : text
}

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

function roleName(role) {
  return { OWNER: '吧主', MOD: '小吧主', MEMBER: '吧友' }[role] || role
}

function roleTagType(role) {
  return { OWNER: 'danger', MOD: 'warning' }[role] || 'info'
}

async function loadGroup() {
  loading.value = true
  try {
    group.value = await getGroup(route.params.id)
    boards.value = group.value.boards || []
  } finally {
    loading.value = false
  }
}

// ===== 吧内帖子 =====
const posts = ref([])
const postsLoading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const boardId = ref(0) // 0 = 全部

async function loadPosts() {
  postsLoading.value = true
  try {
    const params = { page: page.value, size: size.value, groupId: group.value.id }
    if (boardId.value) params.boardId = boardId.value
    const data = await listPosts(params)
    posts.value = data.records
    total.value = data.total
  } finally {
    postsLoading.value = false
  }
}

function reloadPosts() {
  page.value = 1
  loadPosts()
}

function onPage(p) {
  page.value = p
  loadPosts()
}

function goDetail(id) {
  router.push(`/posts/${id}`)
}

function goUser(id) {
  if (id) router.push(`/users/${id}`)
}

function goPost() {
  router.push({ path: '/create', query: { groupId: group.value.id } })
}

// ===== 加入 / 退出 / 解散 =====
async function onJoin() {
  await joinGroup(group.value.id)
  ElMessage.success('已加入')
  await loadGroup()
  reloadPosts()
}

async function onQuit() {
  await ElMessageBox.confirm('退出后需重新加入才能发帖，确定退出吗？', '退出吧', { type: 'warning' })
  await quitGroup(group.value.id)
  ElMessage.success('已退出')
  await loadGroup()
}

async function onDismiss() {
  await ElMessageBox.confirm('解散后吧将无法访问（存量帖子保留），确定解散吗？', '解散本吧', { type: 'error' })
  await dismissGroup(group.value.id)
  ElMessage.success('吧已解散')
  router.push('/groups')
}

// ===== 成员管理 =====
const membersDialog = ref(false)
const members = ref([])
const membersLoading = ref(false)
const membersPage = ref(1)
const membersSize = ref(20)
const membersTotal = ref(0)

function canOperate(m) {
  if (!group.value) return false
  if (group.value.myRole === 'OWNER') return m.role !== 'OWNER'
  // 小吧主仅可移除普通吧友
  return group.value.myRole === 'MOD' && m.role === 'MEMBER'
}

async function loadMembers() {
  membersLoading.value = true
  try {
    const data = await listMembers(group.value.id, { page: membersPage.value, size: membersSize.value })
    members.value = data.records
    membersTotal.value = data.total
  } finally {
    membersLoading.value = false
  }
}

function openMembers() {
  membersPage.value = 1
  membersDialog.value = true
  loadMembers()
}

function onMembersPage(p) {
  membersPage.value = p
  loadMembers()
}

async function onSetRole(m, role) {
  await setMemberRole(group.value.id, m.userId, role)
  ElMessage.success(role === 'MOD' ? '已任命为小吧主' : '已撤销小吧主')
  loadMembers()
}

async function onRemoveMember(m) {
  await ElMessageBox.confirm(`确定将「${m.userNickname}」移出本吧吗？`, '移除成员', { type: 'warning' })
  await removeMember(group.value.id, m.userId)
  ElMessage.success('已移除')
  loadMembers()
  loadGroup()
}

// ===== 板块管理 =====
const boardsDialog = ref(false)
const newBoardName = ref('')
const boardSaving = ref(false)
const renamingId = ref(null)
const renamingName = ref('')

function openBoards() {
  boardsDialog.value = true
}

async function refreshBoards() {
  group.value = await getGroup(route.params.id)
  boards.value = group.value.boards || []
}

async function onAddBoard() {
  const name = newBoardName.value.trim()
  if (!name) {
    ElMessage.warning('请输入板块名')
    return
  }
  boardSaving.value = true
  try {
    await addBoard(group.value.id, name)
    newBoardName.value = ''
    ElMessage.success('板块已创建')
    await refreshBoards()
  } finally {
    boardSaving.value = false
  }
}

function startRename(b) {
  renamingId.value = b.id
  renamingName.value = b.name
}

async function onConfirmRename(b) {
  const name = renamingName.value.trim()
  if (!name || name === b.name) {
    renamingId.value = null
    return
  }
  await renameBoard(group.value.id, b.id, name)
  renamingId.value = null
  ElMessage.success('已重命名')
  await refreshBoards()
}

async function onDeleteBoard(b) {
  await ElMessageBox.confirm(`确定删除板块「${b.name}」吗？`, '删除板块', { type: 'warning' })
  await deleteBoard(group.value.id, b.id)
  ElMessage.success('板块已删除')
  if (boardId.value === b.id) boardId.value = 0
  await refreshBoards()
  reloadPosts()
}

// ===== 编辑资料 =====
const editDialog = ref(false)
const saving = ref(false)
const avatarUploading = ref(false)
const editForm = reactive({ name: '', description: '', avatarUrl: '' })

function openEdit() {
  editForm.name = group.value.name
  editForm.description = group.value.description || ''
  editForm.avatarUrl = group.value.avatarUrl || ''
  editDialog.value = true
}

async function onUploadGroupAvatar({ file }) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return
  }
  avatarUploading.value = true
  try {
    const res = await uploadMedia(file, 'image')
    editForm.avatarUrl = res.url
  } finally {
    avatarUploading.value = false
  }
}

async function onSaveEdit() {
  saving.value = true
  try {
    await updateGroup(group.value.id, { ...editForm })
    ElMessage.success('已保存')
    editDialog.value = false
    await loadGroup()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadGroup()
  loadPosts()
})

// 直接切换吧 id（如从搜索结果进入）时刷新
watch(
  () => route.params.id,
  async (id) => {
    if (!id) return
    boardId.value = 0
    await loadGroup()
    reloadPosts()
  }
)
</script>

<style scoped>
.g-header {
  border-radius: 10px;
  margin-bottom: 16px;
}
.gh-main {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}
.gh-info {
  flex: 1;
  min-width: 0;
}
.gh-name {
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
}
.gh-desc {
  margin-top: 6px;
  font-size: 14px;
  color: var(--el-text-color-regular);
}
.gh-meta {
  margin-top: 8px;
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
.gh-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}
.gh-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.filter {
  margin-bottom: 16px;
}
.post-list {
  min-height: 200px;
}
.post-card {
  margin-bottom: 12px;
  cursor: pointer;
  border-radius: 10px;
}
.post-title {
  font-size: 17px;
  font-weight: 600;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.post-summary {
  color: var(--el-text-color-regular);
  font-size: 14px;
  line-height: 1.6;
  margin-bottom: 10px;
}
.post-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
.author {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}
.author:hover {
  color: var(--el-color-primary);
}
.stats {
  margin-left: auto;
  display: flex;
  gap: 16px;
}
.stats span {
  display: flex;
  align-items: center;
  gap: 4px;
}
.pager {
  margin-top: 16px;
  justify-content: center;
}
.member-list {
  min-height: 120px;
  margin-bottom: 8px;
}
.member {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.m-name {
  font-size: 14px;
}
.m-ops {
  margin-left: auto;
}
.board-add {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
.board-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.board-name {
  flex: 1;
  font-size: 14px;
}
.board-ops {
  margin-left: auto;
}
.avatar-edit {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
