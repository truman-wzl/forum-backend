import { defineStore } from 'pinia'

export const useDraftStore = defineStore('draft', {
  state: () => ({
    draft: null
  }),
  actions: {
    setDraft(d) {
      this.draft = d
    },
    consume() {
      const d = this.draft
      this.draft = null
      return d
    }
  }
})
