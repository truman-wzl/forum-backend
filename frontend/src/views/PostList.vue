<template>
  <div class="page-container">
    <!-- 分类筛选 -->
    <div class="filter">
      <el-radio-group v-model="categoryId" @change="reload">
        <el-radio-button :value="0">全部</el-radio-button>
        <el-radio-button v-for="c in categories" :key="c.id" :value="c.id">
          {{ c.name }}
        </el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="post-list">
      <el-empty v-if="!loading && !posts.length" description="还没有帖子，去发第一条吧~" />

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
          <el-tag
            v-if="p.groupId"
            size="small"
            class="group-tag"
            @click.stop="goGroup(p.groupId)"
          >
            {{ p.groupName }}
          </el-tag>
          <el-tag v-else size="small" type="info">{{ p.categoryName || '未分类' }}</el-tag>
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
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listPosts, listCategories } from '@/api/post'

const route = useRoute()
const router = useRouter()

const posts = ref([])
const categories = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const categoryId = ref(0) // 0 = 全部

function summarize(text) {
  if (!text) return ''
  return text.length > 80 ? text.slice(0, 80) + '…' : text
}

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (categoryId.value) params.categoryId = categoryId.value
    if (route.query.keyword) params.keyword = route.query.keyword
    const data = await listPosts(params) // IPage<Post>
    posts.value = data.records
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

function goDetail(id) {
  router.push(`/posts/${id}`)
}

function goUser(id) {
  if (id) router.push(`/users/${id}`)
}

function goGroup(id) {
  if (id) router.push(`/groups/${id}`)
}

onMounted(async () => {
  categories.value = await listCategories()
  load()
})

// 顶部搜索改变 keyword 时重新加载
watch(
  () => route.query.keyword,
  () => reload()
)
</script>

<style scoped>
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
.group-tag {
  cursor: pointer;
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
