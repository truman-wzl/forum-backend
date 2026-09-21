import request from './request'

// Agent 智能体接口（返回字符串结果）
export const summarize = (data) => request.post('/agent/summary', data)
export const assist = (data) => request.post('/agent/assist', data)
export const guide = (data) => request.post('/agent/guide', data)

// 多轮对话式发帖润色 Agent：携带完整消息历史，返回 { message, draft|null }，多轮生成留足超时
export const chat = (data) => request.post('/agent/chat', data, { timeout: 60000 })

// AI 生图（通义万相）：提交画面描述 → 后端生成并落盘 → 返回 { url }；生图较慢，超时给足 120s
export const genImage = (data) => request.post('/agent/image', data, { timeout: 120000 })
