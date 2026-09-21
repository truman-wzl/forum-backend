import request from './request'

// Agent 智能体接口（返回字符串结果）
export const summarize = (data) => request.post('/agent/summary', data)
export const assist = (data) => request.post('/agent/assist', data)
export const guide = (data) => request.post('/agent/guide', data)

// 多轮对话式发帖润色 Agent：携带完整消息历史，返回 { message, draft|null }，多轮生成留足超时
export const chat = (data) => request.post('/agent/chat', data, { timeout: 60000 })
