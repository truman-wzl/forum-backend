import request from './request'

// 帖子 / 评论 / 点赞 / 分类
export const listCategories = () => request.get('/posts/categories')
export const createPost = (data) => request.post('/posts', data)
export const listPosts = (params) => request.get('/posts', { params })
// 我发布的帖子（分页）
export const listMyPosts = (params) => request.get('/posts/mine', { params })
export const getPost = (id) => request.get(`/posts/${id}`)
export const deletePost = (id) => request.delete(`/posts/${id}`)
export const createComment = (id, data) => request.post(`/posts/${id}/comments`, data)
export const listComments = (id) => request.get(`/posts/${id}/comments`)
export const deleteComment = (commentId) => request.delete(`/posts/comments/${commentId}`)
export const toggleLike = (id) => request.post(`/posts/${id}/like`)
// 帖子配图/视频上传：视频文件大，单独放宽超时
export const uploadMedia = (file, type) => {
  const fd = new FormData()
  fd.append('file', file)
  fd.append('type', type)
  return request.post('/posts/upload', fd, { timeout: type === 'video' ? 600000 : 60000 })
}
