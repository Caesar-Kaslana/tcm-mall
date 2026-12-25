import http from '../utils/request'
import { crud } from './crud'
export const list = () => http.get('/banner/list')
export const admin = crud('banner')
