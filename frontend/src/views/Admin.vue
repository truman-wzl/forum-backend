<template>
  <div class="page-container admin">
    <el-card class="card">
      <template #header><span><el-icon><Setting /></el-icon> 管理后台</span></template>

      <el-tabs v-model="tab" @tab-change="onTabChange">
        <!-- 用户管理 -->
        <el-tab-pane label="用户管理" name="users">
          <div class="toolbar">
            <el-input v-model="userKeyword" placeholder="学号 / 昵称" clearable style="width: 220px" @keyup.enter="loadUsers(1)" />
            <el-button type="primary" :icon="Search" @click="loadUsers(1)">搜索</el-button>
          </div>
          <el-table :data="users" v-loading="loading" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="studentId" label="学号" width="140" />
            <el-table-column prop="nickname" label="昵称" width="140" />
            <el-table-column label="角色" width="120">
              <template #default="{ row }">
                <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'info'">{{ row.role }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="注册时间" />
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button
                  link
                  :type="row.role === 'ADMIN' ? 'warning' : 'success'"
                  @click="toggleRole(row)"
                >
                  {{ row.role === 'ADMIN' ? '设为普通' : '设为管理员' }}
                </el-button>
                <el-button link type="danger" @click="removeUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination class="pager" layout="prev, pager, next" :total="userTotal" :page-size="size" :current-page="userPage" @current-change="loadUsers" />
        </el-tab-pane>

        <!-- 帖子管理 -->
        <el-tab-pane label="帖子管理" name="posts">
          <el-table :data="posts" v-loading="loading" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" show-overflow-tooltip />
            <el-table-column prop="authorId" label="作者ID" width="90" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.status === 'NORMAL' ? 'success' : 'info'">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="likeCount" label="赞" width="60" />
            <el-table-column prop="commentCount" label="评论" width="70" />
            <el-table-column prop="createdAt" label="发布时间" width="180" />
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button v-if="row.status === 'NORMAL'" link type="danger" @click="removePost(row)">删除</el-button>
                <el-button v-else link type="success" @click="restorePost(row)">恢复</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination class="pager" layout="prev, pager, next" :total="postTotal" :page-size="size" :current-page="postPage" @current-change="loadPosts" />
        </el-tab-pane>

        <!-- 评论管理 -->
        <el-tab-pane label="评论管理" name="comments">
          <el-table :data="comments" v-loading="loading" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="postId" label="帖子ID" width="90" />
            <el-table-column prop="authorId" label="作者ID" width="90" />
            <el-table-column prop="content" label="内容" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.status === 'NORMAL' ? 'success' : 'info'">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="180" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button link type="danger" @click="removeComment(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination class="pager" layout="prev, pager, next" :total="commentTotal" :page-size="size" :current-page="commentPage" @current-change="loadComments" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Setting, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  adminListUsers, adminChangeRole, adminDeleteUser,
  adminListPosts, adminDeletePost, adminRestorePost,
  adminListComments, adminDeleteComment
} from '@/api/admin'

const tab = ref('users')
const loading = ref(false)
const size = 10

// users
const users = ref([])
const userPage = ref(1)
const userTotal = ref(0)
const userKeyword = ref('')
// posts
const posts = ref([])
const postPage = ref(1)
const postTotal = ref(0)
// comments
const comments = ref([])
const commentPage = ref(1)
const commentTotal = ref(0)

async function loadUsers(p = userPage.value) {
  userPage.value = p
  loading.value = true
  try {
    const data = await adminListUsers({ page: p, size, keyword: userKeyword.value || undefined })
    users.value = data.records
    userTotal.value = data.total
  } finally {
    loading.value = false
  }
}

async function toggleRole(row) {
  const role = row.role === 'ADMIN' ? 'USER' : 'ADMIN'
  await ElMessageBox.confirm(`将「${row.nickname}」设为 ${role}？`, '提示', { type: 'warning' })
  await adminChangeRole(row.id, role)
  ElMessage.success('修改成功')
  loadUsers()
}

async function removeUser(row) {
  await ElMessageBox.confirm(`确定删除用户「${row.nickname}」？`, '提示', { type: 'warning' })
  await adminDeleteUser(row.id)
  ElMessage.success('已删除')
  loadUsers()
}

async function loadPosts(p = postPage.value) {
  postPage.value = p
  loading.value = true
  try {
    const data = await adminListPosts({ page: p, size })
    posts.value = data.records
    postTotal.value = data.total
  } finally {
    loading.value = false
  }
}

async function removePost(row) {
  await ElMessageBox.confirm(`确定删除帖子「${row.title}」？`, '提示', { type: 'warning' })
  await adminDeletePost(row.id)
  ElMessage.success('已删除')
  loadPosts()
}

async function restorePost(row) {
  await adminRestorePost(row.id)
  ElMessage.success('已恢复')
  loadPosts()
}

async function loadComments(p = commentPage.value) {
  commentPage.value = p
  loading.value = true
  try {
    const data = await adminListComments({ page: p, size })
    comments.value = data.records
    commentTotal.value = data.total
  } finally {
    loading.value = false
  }
}

async function removeComment(row) {
  await ElMessageBox.confirm('确定删除这条评论？', '提示', { type: 'warning' })
  await adminDeleteComment(row.id)
  ElMessage.success('已删除')
  loadComments()
}

function onTabChange(name) {
  if (name === 'users') loadUsers()
  else if (name === 'posts') loadPosts()
  else if (name === 'comments') loadComments()
}

onMounted(loadUsers)
</script>

<style scoped>
.admin {
  max-width: 1100px;
  margin: 0 auto;
}
.card {
  border-radius: 10px;
}
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}
.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>
