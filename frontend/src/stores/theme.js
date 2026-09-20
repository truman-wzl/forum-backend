import { defineStore } from 'pinia'

// 主题存储：浅色/深色模式，持久化到 localStorage
const KEY = 'forum_dark'

export const useThemeStore = defineStore('theme', {
  state: () => ({
    dark: localStorage.getItem(KEY) === '1'
  }),
  actions: {
    /** 把当前状态同步到 <html class="dark"> */
    apply() {
      document.documentElement.classList.toggle('dark', this.dark)
    },
    /** 小太阳/小月亮切换 */
    toggle() {
      this.dark = !this.dark
      localStorage.setItem(KEY, this.dark ? '1' : '0')
      this.apply()
    }
  }
})
