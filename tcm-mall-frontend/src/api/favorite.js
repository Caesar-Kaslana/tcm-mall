import http from '../utils/request'
export const list = () => http.get('/favorite/list')
export const toggle = (id) => http.post('/favorite/toggle/' + id)
export const check = (id) => http.get('/favorite/check/' + id)
