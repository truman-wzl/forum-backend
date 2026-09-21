<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="brand" @click="router.push('/posts')">
        <el-icon :size="22"><ChatDotRound /></el-icon>
        <span>吉智论坛</span>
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
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: var(--el-color-primary);
  cursor: pointer;
  white-space: nowrap;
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
