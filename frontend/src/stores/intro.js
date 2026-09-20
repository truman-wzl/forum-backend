import { defineStore } from 'pinia'

// 开场转场动画（拨云见日）的显隐状态。
// 由「登录/注册成功后进入论坛」这一动作触发，而非页面加载时自动播放。
export const useIntroStore = defineStore('intro', {
  state: () => ({
    active: false
  }),
  actions: {
    /** 触发一次转场；尊重系统「减弱动态效果」设置，命中则不播放 */
    trigger() {
      const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
      if (reduce) return
      this.active = true
    },
    /** 动画结束或用户跳过时收起遮罩 */
    finish() {
      this.active = false
    }
  }
})
