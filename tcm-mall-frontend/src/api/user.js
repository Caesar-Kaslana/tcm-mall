import http from '../utils/request'
import { crud } from './crud'
export const login = (data) => http.post('/user/login', data)
export const register = (data) => http.post('/user/register', data)
export const logout = () => http.post('/user/logout')
export const info = () => http.get('/user/info')
export const updateProfile = (data) => http.put('/user/update', data)
export const changePassword = (data) => http.put('/user/password', data)
export const users = (params) => http.get('/admin/user/list', { params })
export const userRoles = (id) => http.get('/admin/user/' + id + '/roles')
export const assignRole = (userId, roleIds) => http.post('/admin/user/assignRole', { userId, roleIds })
export const userStatus = (id, status) => http.put('/admin/user/status/' + id, { status })
export const roles = crud('role')
export const permissions = crud('permission')
export const roleDetail = (id) => http.get('/admin/role/detail/' + id)
export const rolePermissions = (id) => http.get('/admin/permission/role/' + id)
export const assignPermission = (roleId, permissionIds) =>
  http.post('/admin/role/assignPermission', { roleId, permissionIds })
