import { defineStore } from 'pinia'

export const useIntroStore = defineStore('intro', {
  state: () => ({
    active: false
  }),
  actions: {
    trigger() {
      const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
      if (reduce) return
      this.active = true
    },
    finish() {
      this.active = false
    }
  }
})
