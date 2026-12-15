import request from '@/utils/request'

export interface CurrentUser {
  id: number
  tenantId: number
  username: string
  role: string
}

export function login(username: string, password: string): Promise<string> {
  return request.post('/auth/login', { username, password })
}

export function changePassword(oldPassword: string, newPassword: string): Promise<void> {
  return request.post('/auth/password', { oldPassword, newPassword })
}
