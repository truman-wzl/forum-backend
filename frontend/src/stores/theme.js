import { defineStore } from 'pinia'

const KEY = 'forum_dark'

export const useThemeStore = defineStore('theme', {
  state: () => ({
    dark: localStorage.getItem(KEY) === '1'
  }),
  actions: {
    apply() {
      document.documentElement.classList.toggle('dark', this.dark)
    },
    toggle() {
      this.dark = !this.dark
      localStorage.setItem(KEY, this.dark ? '1' : '0')
      this.apply()
    }
  }
})
