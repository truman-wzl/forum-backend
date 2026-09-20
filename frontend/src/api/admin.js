import request from './request'

// 管理员接口
export const adminListPosts = (params) => request.get('/admin/posts', { params })
export const adminDeletePost = (id) => request.delete(`/admin/posts/${id}`)
export const adminRestorePost = (id) => request.put(`/admin/posts/${id}/restore`)
export const adminListComments = (params) => request.get('/admin/comments', { params })
export const adminDeleteComment = (id) => request.delete(`/admin/comments/${id}`)
export const adminListUsers = (params) => request.get('/admin/users', { params })
export const adminChangeRole = (id, role) => request.put(`/admin/users/${id}/role`, null, { params: { role } })
export const adminDeleteUser = (id) => request.delete(`/admin/users/${id}`)
