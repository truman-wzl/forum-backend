import request from './request'

export const register = (data) => request.post('/users/register', data)
export const login = (data) => request.post('/users/login', data)
export const getUser = (id) => request.get(`/users/${id}`)
export const uploadAvatar = (file) => {
  const fd = new FormData()
  fd.append('file', file)
  return request.post('/users/avatar', fd)
}
export const updateNickname = (nickname) => request.put('/users/nickname', { nickname })

export const changePassword = (data) => request.put('/users/password', data)

export const sendRegisterCode = (email) => request.post('/users/register/code', { email })
export const sendForgotCode = (data) => request.post('/users/forgot/code', data)
export const resetPassword = (data) => request.post('/users/forgot/reset', data)
export const sendEmailCode = (email) => request.post('/users/email/code', { email })
export const bindEmail = (data) => request.put('/users/email', data)

export const getUserProfile = (id) => request.get(`/users/${id}/profile`)
export const toggleFollow = (id) => request.post(`/users/${id}/follow`)
export const listFollowers = (id) => request.get(`/users/${id}/followers`)
export const listFollowing = (id) => request.get(`/users/${id}/following`)
