<template>
  <div class="profile-shell">
    <div class="profile-menu">
      <el-menu :default-active="activeMenu" mode="horizontal" router class="menu">
        <el-menu-item index="/profile/info">
          <el-icon><User /></el-icon>
          <span>个人资料</span>
        </el-menu-item>
        <el-menu-item index="/profile/posts">
          <el-icon><Document /></el-icon>
          <span>我的帖子</span>
        </el-menu-item>
        <el-menu-item index="/profile/stats">
          <el-icon><TrendCharts /></el-icon>
          <span>数据可视化</span>
        </el-menu-item>
        <el-menu-item v-if="myId" :index="`/users/${myId}`">
          <el-icon><HomeFilled /></el-icon>
          <span>我的主页</span>
        </el-menu-item>
      </el-menu>
    </div>
    <div class="profile-body">
      <router-view />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { User, Document, TrendCharts, HomeFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()
// 高亮当前子菜单（直接取完整路径）
const activeMenu = computed(() => route.path)
const myId = computed(() => userStore.user?.id)
</script>

<style scoped>
.profile-shell {
  max-width: 900px;
  margin: 0 auto;
}
.profile-menu {
  margin-bottom: 20px;
}
.menu {
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid var(--el-border-color-light);
}
.menu .el-menu-item {
  flex: 1;
  justify-content: center;
}
.profile-body {
  min-height: 300px;
}
</style>
