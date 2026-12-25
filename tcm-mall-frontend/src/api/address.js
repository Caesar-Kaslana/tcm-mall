import http from '../utils/request'
export const list = () => http.get('/address/list')
export const add = (data) => http.post('/address/add', data)
export const update = (data) => http.put('/address/update', data)
export const remove = (id) => http.delete('/address/delete/' + id)
export const detail = (id) => http.get('/address/detail/' + id)
export const setDefault = (id) => http.put('/address/default/' + id)
