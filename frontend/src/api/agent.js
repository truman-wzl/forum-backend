import request from './request'

// Agent 智能体接口（返回字符串结果）
export const summarize = (data) => request.post('/agent/summary', data)
export const assist = (data) => request.post('/agent/assist', data)
export const guide = (data) => request.post('/agent/guide', data)
