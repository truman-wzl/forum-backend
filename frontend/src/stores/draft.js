import { defineStore } from 'pinia'

// Agent 生成的发帖草稿跨页传递（Agent 页 → 发帖页）。不落 localStorage，刷新即弃。
export const useDraftStore = defineStore('draft', {
  state: () => ({
    draft: null // { title, content, categoryName }
  }),
  actions: {
    setDraft(d) {
      this.draft = d
    },
    // 取出并清空，避免下次进发帖页重复预填
    consume() {
      const d = this.draft
      this.draft = null
      return d
    }
  }
})
