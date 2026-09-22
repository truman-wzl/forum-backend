import request from './request'

export const getRanking = (params) => request.get('/stats/ranking', { params })
