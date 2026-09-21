'use strict'

// 目前仅暴露一个只读标志位；后续如需原生能力（托盘、通知）在此扩展。
const { contextBridge } = require('electron')

contextBridge.exposeInMainWorld('forumDesktop', {
  isDesktop: true,
  platform: process.platform,
})
