import request from './request'

export const summarize = (data) => request.post('/agent/summary', data)
export const assist = (data) => request.post('/agent/assist', data)
export const guide = (data) => request.post('/agent/guide', data)

export const chat = (data) => request.post('/agent/chat', data, { timeout: 60000 })

export const genImage = (data) => request.post('/agent/image', data, { timeout: 120000 })
