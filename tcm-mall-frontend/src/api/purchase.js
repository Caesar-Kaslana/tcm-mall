import http from '../utils/request'
export const list = (params) => http.get('/admin/purchase/list', { params })
export const add = (data) => http.post('/admin/purchase/add', data)
export const detail = (id) => http.get('/admin/purchase/detail/' + id)
