import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import MainLayout from '@/layout/MainLayout.vue'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue') },
  {
    path: '/',
    component: MainLayout,
    meta: { requiresAuth: true }, // 主布局下所有页面都需登录
    children: [
      { path: '', redirect: '/posts' },
      { path: 'posts', name: 'posts', component: () => import('@/views/PostList.vue') },
      { path: 'posts/:id', name: 'post-detail', component: () => import('@/views/PostDetail.vue') },
      { path: 'groups', name: 'groups', component: () => import('@/views/GroupSquare.vue') },
      { path: 'groups/:id', name: 'group-detail', component: () => import('@/views/GroupDetail.vue') },
      { path: 'users/:id', name: 'user-home', component: () => import('@/views/UserHome.vue') },
      { path: 'create', name: 'create', component: () => import('@/views/PostCreate.vue') },
      {
        path: 'profile',
        component: () => import('@/views/profile/ProfileLayout.vue'),
        children: [
          { path: '', redirect: '/profile/info' },
          { path: 'info', name: 'profile-info', component: () => import('@/views/profile/ProfileInfo.vue') },
          { path: 'posts', name: 'profile-posts', component: () => import('@/views/profile/ProfilePosts.vue') },
          { path: 'stats', name: 'profile-stats', component: () => import('@/views/profile/ProfileStats.vue') }
        ]
      },
      { path: 'agent', name: 'agent', component: () => import('@/views/Agent.vue') },
      { path: 'admin', name: 'admin', component: () => import('@/views/Admin.vue'), meta: { requiresAdmin: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/posts' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 全局前置守卫：登录 / 管理员权限校验
router.beforeEach((to) => {
  const token = localStorage.getItem('forum_token')
  const user = JSON.parse(localStorage.getItem('forum_user') || 'null')
  // 已登录还去登录页，直接送回帖子列表
  if (to.path === '/login' && token) {
    return { path: '/posts' }
  }
  if (to.meta.requiresAuth && !token) {
    ElMessage.warning('请先登录')
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && (!user || user.role !== 'ADMIN')) {
    ElMessage.error('需要管理员权限')
    return { path: '/posts' }
  }
  return true
})

export default router
