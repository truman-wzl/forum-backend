'use strict'

const { contextBridge } = require('electron')

contextBridge.exposeInMainWorld('forumDesktop', {
  isDesktop: true,
  platform: process.platform,
})
