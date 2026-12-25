import http from '../utils/request'
import { crud } from './crud'
export const list = () => http.get('/notice/list')
export const admin = crud('notice')
