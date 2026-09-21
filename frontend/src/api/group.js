import request from './request'

// 吧（用户自建社区）
export const listGroups = (params) => request.get('/groups', { params })
// 缺省查自己加入的吧；传 { userId } 查指定用户的（个人主页）
export const listMyGroups = (params) => request.get('/groups/mine', { params })
export const createGroup = (data) => request.post('/groups', data)
export const getGroup = (id) => request.get(`/groups/${id}`)
export const updateGroup = (id, data) => request.put(`/groups/${id}`, data)
export const dismissGroup = (id) => request.delete(`/groups/${id}`)
export const joinGroup = (id) => request.post(`/groups/${id}/join`)
export const quitGroup = (id) => request.post(`/groups/${id}/quit`)

// 成员管理
export const listMembers = (id, params) => request.get(`/groups/${id}/members`, { params })
export const setMemberRole = (id, userId, role) => request.put(`/groups/${id}/members/${userId}/role`, { role })
export const removeMember = (id, userId) => request.delete(`/groups/${id}/members/${userId}`)

// 板块管理
export const listBoards = (id) => request.get(`/groups/${id}/boards`)
export const addBoard = (id, name) => request.post(`/groups/${id}/boards`, { name })
export const renameBoard = (id, boardId, name) => request.put(`/groups/${id}/boards/${boardId}`, { name })
export const deleteBoard = (id, boardId) => request.delete(`/groups/${id}/boards/${boardId}`)
