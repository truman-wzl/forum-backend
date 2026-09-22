<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="brand" @click="router.push('/posts')" title="吉智论坛 · 校园智慧社区">
        <!-- 品牌徽章：外圈旋转光环，悬停时云开日出（呼应登录转场动画） -->
        <div class="badge-ring">
          <svg class="badge" viewBox="0 0 36 36">
            <defs>
              <linearGradient id="brandBg" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0" stop-color="#5aa2ff" />
                <stop offset="1" stop-color="#2f6fe0" />
              </linearGradient>
              <radialGradient id="brandSun" cx="0.5" cy="0.5" r="0.6">
                <stop offset="0" stop-color="#fff7d6" />
                <stop offset="1" stop-color="#ffd85e" />
              </radialGradient>
            </defs>
            <rect x="1" y="1" width="34" height="34" rx="9" fill="url(#brandBg)" />
            <!-- 阳光射线：默认隐藏，悬停浮现 -->
            <g class="rays" stroke="#ffe58a" stroke-width="1.6" stroke-linecap="round">
              <line x1="18" y1="7.2" x2="18" y2="4.6" />
              <line x1="24.2" y1="9.4" x2="26.1" y2="7.5" />
              <line x1="11.8" y1="9.4" x2="9.9" y2="7.5" />
              <line x1="25.8" y1="14.6" x2="28.4" y2="14.1" />
              <line x1="10.2" y1="14.6" x2="7.6" y2="14.1" />
            </g>
            <!-- 太阳（拨云见日的主角） -->
            <circle class="sun" cx="18" cy="13.6" r="5.2" fill="url(#brandSun)" />
            <!-- 云层 -->
            <g class="cloud" fill="#ffffff">
              <circle cx="16.4" cy="20.4" r="4.4" />
              <ellipse cx="13.4" cy="23.4" rx="6" ry="4" />
              <ellipse cx="21.6" cy="23.2" rx="6.6" ry="4.4" />
            </g>
          </svg>
        </div>
        <div class="wordmark">
          <p class="name"><b>吉智</b><span>论坛</span></p>
          <p class="tagline">校园智慧社区</p>
        </div>
      </div>

      <div class="search">
        <el-input v-model="keyword" placeholder="搜索帖子标题…" clearable @keyup.enter="onSearch">
          <template #append>
            <el-button :icon="Search" @click="onSearch" />
          </template>
        </el-input>
      </div>

      <div class="user-area">
        <el-tooltip :content="theme.dark ? '切换到浅色模式' : '切换到深色模式'" placement="bottom">
          <el-button circle :icon="theme.dark ? Moon : Sunny" @click="theme.toggle()" />
        </el-tooltip>
        <template v-if="userStore.isLogin">
          <el-button type="primary" :icon="EditPen" @click="router.push('/create')">发帖</el-button>
          <el-dropdown>
            <span class="user-info">
              <el-avatar :size="30" :src="userStore.user?.avatarUrl">
                {{ userStore.user?.nickname?.[0] }}
              </el-avatar>
              <span class="nick">{{ userStore.user?.nickname }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item :icon="User" @click="router.push('/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item :icon="Postcard" @click="triggerAvatarPick">更改头像</el-dropdown-item>
                <el-dropdown-item v-if="userStore.isAdmin" @click="router.push('/admin')">
                  管理后台
                </el-dropdown-item>
                <el-dropdown-item divided @click="onLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <el-button v-else type="primary" @click="router.push('/login')">登录 / 注册</el-button>
      </div>

      <input
        ref="avatarInput"
        type="file"
        accept="image/jpeg,image/png,image/gif,image/webp"
        style="display: none"
        @change="onAvatarFileChange"
      />
    </el-header>

    <el-container class="body">
      <el-aside width="200px" class="aside">
        <el-menu :default-active="activeMenu" router>
          <el-menu-item index="/posts">
            <el-icon><List /></el-icon><span>全部帖子</span>
          </el-menu-item>
          <el-menu-item index="/groups">
            <el-icon><Compass /></el-icon><span>吧广场</span>
          </el-menu-item>
          <el-menu-item index="/create">
            <el-icon><EditPen /></el-icon><span>发布帖子</span>
          </el-menu-item>
          <el-menu-item index="/agent">
            <el-icon><MagicStick /></el-icon><span>AI 助手</span>
          </el-menu-item>
          <el-menu-item v-if="userStore.isAdmin" index="/admin">
            <el-icon><Setting /></el-icon><span>管理后台</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, EditPen, Postcard, User, Sunny, Moon } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'
import { uploadAvatar } from '@/api/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const theme = useThemeStore()
const keyword = ref(route.query.keyword || '')
const avatarInput = ref(null)

function triggerAvatarPick() {
  avatarInput.value?.click()
}

async function onAvatarFileChange(e) {
  const file = e.target.files?.[0]
  e.target.value = '' // 重置，允许重复选择同一文件
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return
  }
  try {
    const user = await uploadAvatar(file)
    userStore.setUser(user)
    ElMessage.success('头像更新成功')
  } catch {
    // request.js 拦截器已提示错误信息
  }
}

// 帖子/吧详情等子路由时，高亮对应一级菜单
const activeMenu = computed(() => {
  if (route.path.startsWith('/posts')) return '/posts'
  if (route.path.startsWith('/groups')) return '/groups'
  return route.path
})

function onSearch() {
  router.push({ path: '/posts', query: keyword.value ? { keyword: keyword.value } : {} })
}

function onLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100%;
}
.header {
  display: flex;
  align-items: center;
  gap: 24px;
  background: var(--el-bg-color);
  border-bottom: 1px solid var(--el-border-color-light);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}
.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  cursor: pointer;
  white-space: nowrap;
  user-select: none;
}
/* 旋转光环：conic 渐变伪元素，徽章盖住中心后只露出外圈 */
.badge-ring {
  position: relative;
  width: 36px;
  height: 36px;
  flex: none;
}
.badge-ring::before {
  content: '';
  position: absolute;
  inset: -3px;
  border-radius: 13px;
  background: conic-gradient(from 0deg, transparent 0 28%, #4da3ff 44%, #8fe3ff 54%, #4da3ff 62%, transparent 76% 100%);
  animation: brand-spin 7s linear infinite;
  opacity: 0.75;
}
.badge {
  position: relative;
  z-index: 1;
  width: 36px;
  height: 36px;
  display: block;
  border-radius: 10px;
  box-shadow: 0 2px 8px rgba(47, 111, 224, 0.35);
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}
.brand:hover .badge {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(47, 111, 224, 0.45);
}
/* 拨云见日微动效：悬停时云滑开、太阳升起、射线浮现 */
.sun,
.rays,
.cloud {
  transform-box: fill-box;
  transform-origin: center;
  transition: transform 0.55s ease, opacity 0.55s ease;
}
.brand:hover .cloud {
  transform: translate(7.5px, 2px);
  opacity: 0.12;
}
.brand:hover .sun {
  transform: translateY(-1.6px) scale(1.12);
}
.rays {
  opacity: 0;
}
.brand:hover .rays {
  opacity: 1;
}
@keyframes brand-spin {
  to { transform: rotate(360deg); }
}
.wordmark .name {
  margin: 0;
  font-size: 19px;
  line-height: 1.2;
  letter-spacing: 0.5px;
}
.name b {
  font-weight: 800;
  background: linear-gradient(92deg, #3f8cff, #5ec8ff);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.name span {
  font-weight: 600;
  margin-left: 2px;
  color: var(--el-text-color-primary);
}
.tagline {
  margin: 0;
  font-size: 10.5px;
  letter-spacing: 3.5px;
  color: var(--el-text-color-secondary);
}
.search {
  flex: 1;
  max-width: 520px;
}
.user-area {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 16px;
}
.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}
.nick {
  font-size: 14px;
}
.body {
  height: calc(100% - 60px);
}
.aside {
  background: var(--el-bg-color);
  border-right: 1px solid var(--el-border-color-light);
}
.main {
  background: var(--el-bg-color-page);
  overflow-y: auto;
}
</style>
