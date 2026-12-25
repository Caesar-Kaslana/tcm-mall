import http from '../utils/request'
export const goodsReviews = (id, params) => http.get('/goods/' + id + '/reviews', { params })
export const addReview = (data) => http.post('/review/add', data)
export const myReviews = () => http.get('/review/my')
export const adminReviews = (params) => http.get('/admin/review/list', { params })
export const replyReview = (id, reply) => http.put('/admin/review/reply/' + id, { reply })
export const deleteReview = (id) => http.delete('/admin/review/delete/' + id)
