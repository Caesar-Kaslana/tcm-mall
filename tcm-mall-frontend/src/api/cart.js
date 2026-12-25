import http from '../utils/request'
export const list = () => http.get('/cart/list')
export const add = (goodsId, quantity) => http.post('/cart/add', { goodsId, quantity })
export const update = (id, quantity) => http.put('/cart/update/' + id, { quantity })
export const remove = (id) => http.delete('/cart/delete/' + id)
