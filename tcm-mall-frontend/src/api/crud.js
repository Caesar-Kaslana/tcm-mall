import http from '../utils/request'
export const crud = (entity) => {
  const base = '/admin/' + entity
  return {
    list: (params) => http.get(base + '/list', { params }),
    add: (data) => http.post(base + '/add', data),
    update: (data) => http.put(base + '/update', data),
    remove: (id) => http.delete(base + '/delete/' + id),
  }
}
