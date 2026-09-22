<template>
  <div class="my-posts">
    <div v-loading="loading" class="list">
      <el-empty v-if="!loading && !posts.length" description="你还没有发过帖子~">
        <el-button type="primary" @click="$router.push('/create')">去发帖</el-button>
      </el-empty>

      <el-card v-for="p in posts" :key="p.id" class="post-card" shadow="hover">
        <div class="post-title" @click="goDetail(p.id)">
          {{ p.title }}
          <el-tag v-if="p.imageUrl" size="small" type="success" effect="plain">图</el-tag>
          <el-tag v-if="p.videoUrl" size="small" type="warning" effect="plain">视</el-tag>
        </div>
        <div class="post-summary" @click="goDetail(p.id)">{{ summarize(p.content) }}</div>
        <div class="post-meta">
          <el-tag v-if="p.groupId" size="small">{{ p.groupName }}</el-tag>
          <el-tag v-else size="small" type="info">{{ p.categoryName || '未分类' }}</el-tag>
          <span class="text-muted">{{ fmt(p.createdAt) }}</span>
          <span class="stats">
            <span><el-icon><Star /></el-icon> {{ p.likeCount }}</span>
            <span><el-icon><ChatLineSquare /></el-icon> {{ p.commentCount }}</span>
          </span>
          <el-button link type="danger" :icon="Delete" @click="onDelete(p)">删除</el-button>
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
  </div>
</template>

<script setup>


import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Star, ChatLineSquare, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMyPosts, deletePost } from '@/api/post'

const router = useRouter()
const posts = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

function summarize(text) {
  if (!text) return ''
  return text.length > 80 ? text.slice(0, 80) + '…' : text
}
function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}
function goDetail(id) {
  router.push(`/posts/${id}`)
}

async function load() {
  loading.value = true
  try {
    const data = await listMyPosts({ page: page.value, size: size.value })
    posts.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function onPage(p) {
  page.value = p
  load()
}

async function onDelete(p) {
  try {
    await ElMessageBox.confirm(`确定删除《${p.title}》吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deletePost(p.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(load)


</script>

<style scoped>


.list {
  min-height: 200px;
}
.post-card {
  margin-bottom: 12px;
  border-radius: 10px;
}
.post-title {
  font-size: 17px;
  font-weight: 600;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.post-summary {
  color: var(--el-text-color-regular);
  font-size: 14px;
  line-height: 1.6;
  margin-bottom: 10px;
  cursor: pointer;
}
.post-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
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


</style>
