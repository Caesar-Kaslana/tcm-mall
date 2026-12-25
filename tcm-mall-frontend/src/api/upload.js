import http from '../utils/request'
export function uploadImage(file) {
  const body = new FormData()
  body.append('file', file)
  return http.post('/upload/image', body)
}
