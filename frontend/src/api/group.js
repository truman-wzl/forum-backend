import request from './request'

export const listGroups = (params) => request.get('/groups', { params })
export const listMyGroups = (params) => request.get('/groups/mine', { params })
export const createGroup = (data) => request.post('/groups', data)
export const getGroup = (id) => request.get(`/groups/${id}`)
export const updateGroup = (id, data) => request.put(`/groups/${id}`, data)
export const dismissGroup = (id) => request.delete(`/groups/${id}`)
export const joinGroup = (id) => request.post(`/groups/${id}/join`)
export const quitGroup = (id) => request.post(`/groups/${id}/quit`)

export const listMembers = (id, params) => request.get(`/groups/${id}/members`, { params })
export const setMemberRole = (id, userId, role) => request.put(`/groups/${id}/members/${userId}/role`, { role })
export const removeMember = (id, userId) => request.delete(`/groups/${id}/members/${userId}`)

export const listBoards = (id) => request.get(`/groups/${id}/boards`)
export const addBoard = (id, name) => request.post(`/groups/${id}/boards`, { name })
export const renameBoard = (id, boardId, name) => request.put(`/groups/${id}/boards/${boardId}`, { name })
export const deleteBoard = (id, boardId) => request.delete(`/groups/${id}/boards/${boardId}`)
