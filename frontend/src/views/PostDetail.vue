<template>
  <div v-loading="loading" class="page-container detail">
    <el-page-header class="ph" @back="router.back()">
      <template #content><span class="ph-title">帖子详情</span></template>
    </el-page-header>

    <el-card v-if="post" class="post-card">
      <h1 class="title">{{ post.title }}</h1>
      <div class="meta">
        <el-tag
          v-if="post.groupId"
          size="small"
          class="group-tag"
          @click="goGroup(post.groupId)"
        >
          {{ post.groupName }} › {{ post.boardName }}
        </el-tag>
        <el-tag v-else size="small" type="info">{{ post.categoryName || '未分类' }}</el-tag>
        <span class="author" @click="goUser(post.authorId)">
          <el-avatar :size="24" :src="post.authorAvatar">{{ post.authorNickname?.[0] }}</el-avatar>
          {{ post.authorNickname }}
        </span>
        <span class="text-muted">{{ fmt(post.createdAt) }}</span>
      </div>
      <div class="content">{{ post.content }}</div>
      <el-image
        v-if="post.imageUrl"
        :src="post.imageUrl"
        fit="contain"
        class="post-image"
        :preview-src-list="[post.imageUrl]"
        preview-teleported
      />
      <video v-if="post.videoUrl" :src="post.videoUrl" controls class="post-video"></video>
      <div class="actions">
        <el-button
          :type="post.liked ? 'primary' : 'default'"
          :icon="Star"
          round
          @click="onLike"
        >
          点赞 {{ post.likeCount }}
        </el-button>
        <el-button
          v-if="post.authorId !== myId"
          :type="post.authorFollowed ? 'default' : 'primary'"
          plain
          round
          :loading="followLoading"
          @click="onFollowAuthor"
        >
          {{ post.authorFollowed ? '已关注作者' : '关注作者' }}
        </el-button>
        <el-button
          v-if="canDelete(post.authorId)"
          type="danger"
          plain
          :icon="Delete"
          round
          @click="onDeletePost"
        >
          删除帖子
        </el-button>
      </div>
    </el-card>

    <!-- 评论输入 -->
    <el-card class="comment-box">
      <div v-if="replyTo" class="reply-hint">
        正在回复 <b>{{ replyTo.authorNickname }}</b>
        <el-button link type="primary" @click="replyTo = null">取消</el-button>
      </div>
      <el-input v-model="commentText" type="textarea" :rows="3" placeholder="说点什么…" />
      <div class="comment-box-foot">
        <el-button type="primary" :loading="submitting" @click="onComment">
          {{ replyTo ? '回复' : '发表评论' }}
        </el-button>
      </div>
    </el-card>

    <!-- 评论列表 -->
    <el-card class="comment-list">
      <div class="cl-head">全部评论（{{ post?.commentCount || 0 }}）</div>
      <el-empty v-if="!comments.length" description="还没有评论" />
      <div v-for="c in comments" :key="c.id" class="comment">
        <div class="c-main">
          <el-avatar :size="32" :src="c.authorAvatar">{{ c.authorNickname?.[0] }}</el-avatar>
          <div class="c-body">
            <div class="c-top">
              <span class="c-name" @click="goUser(c.authorId)">{{ c.authorNickname }}</span>
              <span class="text-muted">{{ fmt(c.createdAt) }}</span>
            </div>
            <div class="c-text">{{ c.content }}</div>
            <div class="c-ops">
              <el-button link type="primary" size="small" @click="startReply(c)">回复</el-button>
              <el-button
                v-if="canDelete(c.authorId)"
                link
                type="danger"
                size="small"
                @click="onDeleteComment(c.id)"
              >
                删除
              </el-button>
            </div>
          </div>
        </div>
        <!-- 子回复 -->
        <div v-if="c.children?.length" class="children">
          <div v-for="r in c.children" :key="r.id" class="comment sub">
            <div class="c-main">
              <el-avatar :size="26" :src="r.authorAvatar">{{ r.authorNickname?.[0] }}</el-avatar>
              <div class="c-body">
                <div class="c-top">
                  <span class="c-name" @click="goUser(r.authorId)">{{ r.authorNickname }}</span>
                  <span class="text-muted">{{ fmt(r.createdAt) }}</span>
                </div>
                <div class="c-text">{{ r.content }}</div>
                <div class="c-ops">
                  <el-button link type="primary" size="small" @click="startReply(c, r)">回复</el-button>
                  <el-button
                    v-if="canDelete(r.authorId)"
                    link
                    type="danger"
                    size="small"
                    @click="onDeleteComment(r.id)"
                  >
                    删除
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPost, listComments, toggleLike, createComment, deleteComment, deletePost } from '@/api/post'
import { toggleFollow } from '@/api/user'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const postId = route.params.id
const post = ref(null)
const comments = ref([])
const loading = ref(false)
const submitting = ref(false)
const commentText = ref('')
const followLoading = ref(false)
const replyTo = ref(null) // { 顶级评论, 被回复评论 }

const myId = computed(() => userStore.user?.id)
function canDelete(authorId) {
  return userStore.isAdmin || authorId === myId.value
}

function goUser(id) {
  if (id) router.push(`/users/${id}`)
}

function goGroup(id) {
  if (id) router.push(`/groups/${id}`)
}

async function onFollowAuthor() {
  followLoading.value = true
  try {
    const { followed } = await toggleFollow(post.value.authorId)
    post.value.authorFollowed = followed
    ElMessage.success(followed ? '已关注作者' : '已取消关注')
  } finally {
    followLoading.value = false
  }
}

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

async function load() {
  loading.value = true
  try {
    post.value = await getPost(postId)
    comments.value = await listComments(postId)
  } finally {
    loading.value = false
  }
}

async function onLike() {
  const res = await toggleLike(postId) // { liked }
  post.value.liked = res.liked
  post.value.likeCount += res.liked ? 1 : -1
}

function startReply(top, child) {
  // 一级嵌套：回复子评论时挂到其顶级父评论下
  replyTo.value = child ? { root: top, target: child } : { root: top, target: top }
  commentText.value = child ? `回复 @${child.authorNickname}：` : `回复 @${top.authorNickname}：`
}

async function onComment() {
  if (!commentText.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  submitting.value = true
  try {
    const body = { content: commentText.value }
    if (replyTo.value) body.parentId = replyTo.value.root.id
    await createComment(postId, body)
    ElMessage.success('评论成功')
    commentText.value = ''
    replyTo.value = null
    await load()
  } finally {
    submitting.value = false
  }
}

async function onDeleteComment(id) {
  await ElMessageBox.confirm('确定删除这条评论？', '提示', { type: 'warning' })
  await deleteComment(id)
  ElMessage.success('已删除')
  await load()
}

async function onDeletePost() {
  await ElMessageBox.confirm('确定删除这个帖子？', '提示', { type: 'warning' })
  await deletePost(postId)
  ElMessage.success('已删除')
  router.push('/posts')
}

onMounted(load)
</script>

<style scoped>
.detail {
  max-width: 900px;
  margin: 0 auto;
}
.ph {
  margin-bottom: 12px;
}
.ph-title {
  font-size: 16px;
  font-weight: 600;
}
.post-card,
.comment-box,
.comment-list {
  margin-bottom: 14px;
  border-radius: 10px;
}
.title {
  font-size: 22px;
  margin: 0 0 12px;
}
.meta {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 14px;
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
.content {
  white-space: pre-wrap;
  line-height: 1.8;
  font-size: 15px;
  color: var(--el-text-color-primary);
  margin-bottom: 16px;
}
.actions {
  display: flex;
  gap: 12px;
}
.post-image {
  max-width: 100%;
  border-radius: 8px;
  margin-bottom: 16px;
  display: block;
}
.post-video {
  width: 100%;
  max-height: 480px;
  border-radius: 8px;
  background: #000;
  margin-bottom: 16px;
}
.reply-hint {
  margin-bottom: 8px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
.comment-box-foot {
  margin-top: 10px;
  text-align: right;
}
.cl-head {
  font-weight: 600;
  margin-bottom: 12px;
}
.comment {
  padding: 10px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.comment:last-child {
  border-bottom: none;
}
.c-main {
  display: flex;
  gap: 10px;
}
.c-body {
  flex: 1;
}
.c-top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}
.c-name {
  font-weight: 600;
  font-size: 14px;
  cursor: pointer;
}
.c-name:hover {
  color: var(--el-color-primary);
}
.c-text {
  font-size: 14px;
  line-height: 1.6;
  color: var(--el-text-color-primary);
}
.c-ops {
  margin-top: 2px;
}
.children {
  margin: 8px 0 0 42px;
  padding-left: 12px;
  border-left: 2px solid var(--el-border-color-lighter);
}
.sub {
  border-bottom: none;
  padding: 6px 0;
}
</style>
