<template>
  <div class="user-home" v-loading="loading">
    <!-- 头部资料卡 -->
    <el-card class="head-card" shadow="never">
      <div class="head">
        <el-avatar :size="80" :src="profile?.avatarUrl">{{ profile?.nickname?.[0] }}</el-avatar>
        <div class="head-main">
          <div class="name-row">
            <span class="name">{{ profile?.nickname }}</span>
            <el-tag v-if="profile?.role === 'ADMIN'" size="small" type="danger" effect="light">管理员</el-tag>
          </div>
          <div class="sub">学号 {{ profile?.studentId }} · 加入于 {{ fmt(profile?.createdAt) }}</div>
          <div class="counts">
            <span><b>{{ profile?.postCount ?? 0 }}</b> 帖子</span>
            <span><b>{{ profile?.followingCount ?? 0 }}</b> 关注</span>
            <span><b>{{ profile?.followerCount ?? 0 }}</b> 粉丝</span>
          </div>
        </div>
        <div class="head-action">
          <el-button v-if="profile?.self" :icon="EditPen" @click="$router.push('/profile')">编辑资料</el-button>
          <el-button
            v-else
            :type="profile?.followedByMe ? 'default' : 'primary'"
            :loading="followLoading"
            @click="onToggleFollow"
          >
            {{ profile?.followedByMe ? '已关注' : '+ 关注' }}
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- Tab 区 -->
    <el-card class="body-card" shadow="never">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <el-tab-pane label="TA的帖子" name="posts">
          <div v-loading="postsLoading" class="list">
            <el-empty v-if="!postsLoading && !posts.length" description="还没有发布过帖子~" />
            <div v-for="p in posts" :key="p.id" class="post-row" @click="$router.push(`/posts/${p.id}`)">
              <div class="post-title">
                {{ p.title }}
                <el-tag v-if="p.imageUrl" size="small" type="success" effect="plain">图</el-tag>
                <el-tag v-if="p.videoUrl" size="small" type="warning" effect="plain">视</el-tag>
              </div>
              <div class="post-meta">
                <span>{{ fmt(p.createdAt) }}</span>
                <span><el-icon><Star /></el-icon> {{ p.likeCount }}</span>
                <span><el-icon><ChatLineSquare /></el-icon> {{ p.commentCount }}</span>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane :label="`${profile?.self ? '我的吧' : 'TA的吧'} ${groups.length}`" name="groups">
          <div class="list">
            <el-empty v-if="!groups.length" :description="profile?.self ? '还没有加入任何吧~' : 'TA 还没有加入任何吧~'" />
            <div v-for="g in groups" :key="g.id" class="group-row" @click="$router.push(`/groups/${g.id}`)">
              <el-avatar :size="42" :src="g.avatarUrl">{{ g.name?.[0] }}</el-avatar>
              <div class="group-main">
                <div class="group-name">
                  {{ g.name }}
                  <el-tag v-if="g.myRole === 'OWNER'" size="small" type="danger" effect="plain">吧主</el-tag>
                  <el-tag v-else-if="g.joined" size="small" type="success" effect="plain">已加入</el-tag>
                </div>
                <div class="group-desc">{{ g.description || '这个吧还没有简介' }}</div>
              </div>
              <div class="group-meta">{{ g.memberCount }} 吧友 · {{ g.boardCount }} 板块</div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane :label="`粉丝 ${profile?.followerCount ?? 0}`" name="followers">
          <UserList :items="followers" empty="还没有粉丝~" @refresh="refreshProfile" />
        </el-tab-pane>

        <el-tab-pane :label="`关注 ${profile?.followingCount ?? 0}`" name="following">
          <UserList :items="following" empty="还没有关注任何人~" @refresh="refreshProfile" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { EditPen, Star, ChatLineSquare } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getUserProfile, toggleFollow, listFollowers, listFollowing } from '@/api/user'
import { listPosts } from '@/api/post'
import { listMyGroups } from '@/api/group'
import UserList from '@/components/UserList.vue'

const route = useRoute()
const uid = Number(route.params.id)

const loading = ref(false)
const postsLoading = ref(false)
const followLoading = ref(false)
const profile = ref(null)
const tab = ref('posts')
const posts = ref([])
const groups = ref([])
const followers = ref([])
const following = ref([])

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

async function refreshProfile() {
  profile.value = await getUserProfile(uid)
}

async function loadPosts() {
  postsLoading.value = true
  try {
    const data = await listPosts({ page: 1, size: 50, authorId: uid })
    posts.value = data.records
  } finally {
    postsLoading.value = false
  }
}

async function loadGroups() {
  groups.value = await listMyGroups({ userId: uid })
}

async function loadFollowers() {
  followers.value = await listFollowers(uid)
}

async function loadFollowing() {
  following.value = await listFollowing(uid)
}

function onTabChange(name) {
  if (name === 'posts' && !posts.value.length) loadPosts()
  if (name === 'followers' && !followers.value.length) loadFollowers()
  if (name === 'following' && !following.value.length) loadFollowing()
}

async function onToggleFollow() {
  followLoading.value = true
  try {
    const { followed } = await toggleFollow(uid)
    profile.value.followedByMe = followed
    profile.value.followerCount += followed ? 1 : -1
    ElMessage.success(followed ? '关注成功' : '已取消关注')
    // 若正在看列表，同步刷新
    if (tab.value === 'followers') await loadFollowers()
  } finally {
    followLoading.value = false
  }
}

async function initAll() {
  loading.value = true
  try {
    await refreshProfile()
    tab.value = 'posts'
    await Promise.all([loadPosts(), loadGroups(), loadFollowers(), loadFollowing()])
  } finally {
    loading.value = false
  }
}

onMounted(initAll)

// 从一个用户主页跳到另一个（点粉丝/关注里的头像）时重载
watch(() => route.params.id, (nv) => {
  if (nv) {
    const id = Number(nv)
    followers.value = []
    following.value = []
    posts.value = []
    groups.value = []
    initAll()
  }
})
</script>

<style scoped>
.user-home {
  max-width: 820px;
  margin: 0 auto;
}
.head-card {
  border-radius: 12px;
  margin-bottom: 16px;
}
.head {
  display: flex;
  align-items: center;
  gap: 18px;
}
.head-main {
  flex: 1;
}
.name-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.name {
  font-size: 20px;
  font-weight: 700;
}
.sub {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}
.counts {
  margin-top: 10px;
  display: flex;
  gap: 22px;
  font-size: 14px;
  color: var(--el-text-color-regular);
}
.counts b {
  font-size: 17px;
  margin-right: 3px;
}
.body-card {
  border-radius: 12px;
}
.list {
  min-height: 120px;
}
.post-row {
  padding: 12px 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
}
.post-row:last-child {
  border-bottom: none;
}
.post-row:hover {
  background: var(--el-fill-color-light);
}
.post-title {
  font-size: 15px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}
.post-meta {
  margin-top: 6px;
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.post-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}
.group-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
}
.group-row:last-child {
  border-bottom: none;
}
.group-row:hover {
  background: var(--el-fill-color-light);
}
.group-main {
  flex: 1;
  min-width: 0;
}
.group-name {
  font-size: 15px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}
.group-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.group-meta {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
}
</style>
