import http from '../utils/request'
import { crud } from './crud'
export const goodsList = (params) => http.get('/goods/list', { params })
export const goodsDetail = (id) => http.get('/goods/detail/' + id)
export const categories = (parentId) => http.get('/goods/category/list', { params: { parentId } })
export { goodsReviews } from './review'
export const adminGoods = crud('goods')
export const adminCategory = crud('category')
export const goodsStatus = (id, status) =>
  http.put('/admin/goods/status/' + id, null, { params: { status } })
export const lowStock = (threshold) => http.get('/admin/goods/lowStock', { params: { threshold } })
