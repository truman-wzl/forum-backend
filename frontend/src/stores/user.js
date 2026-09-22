import { defineStore } from 'pinia'
import { login as loginApi } from '@/api/user'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('forum_token') || '',
    user: JSON.parse(localStorage.getItem('forum_user') || 'null')
  }),
  getters: {
    isLogin: (s) => !!s.token,
    isAdmin: (s) => !!s.user && s.user.role === 'ADMIN'
  },
  actions: {
    async login(payload) {
      const data = await loginApi(payload)
      this.setAuth(data.token, data.user)
      return data
    },
    setAuth(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem('forum_token', token)
      localStorage.setItem('forum_user', JSON.stringify(user))
    },
    setUser(user) {
      this.user = user
      localStorage.setItem('forum_user', JSON.stringify(user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('forum_token')
      localStorage.removeItem('forum_user')
    }
  }
})
