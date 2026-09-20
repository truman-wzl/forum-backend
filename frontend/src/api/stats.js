import request from './request'

// 榜单统计：scope=site|mine, window=all|day|week, dimension=heat|like|comment
export const getRanking = (params) => request.get('/stats/ranking', { params })
