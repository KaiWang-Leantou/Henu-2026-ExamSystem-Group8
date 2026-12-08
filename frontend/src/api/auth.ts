import request from './request'

/** 会话中的角色（后端返回大写） */
export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT'

/** 登录表单选择的角色（提交给后端，小写） */
export type LoginRole = 'admin' | 'teacher' | 'student'

export interface LoginPayload {
  role: LoginRole
  name: string
  password?: string
  examPass?: string
}

export interface LoginResult {
  role: Role
  id: number
  name: string
  fullName: string
  mustChangePass: boolean
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

export function login(payload: LoginPayload) {
  return request.post<never, LoginResult>('/auth/login', payload)
}

export function me() {
  return request.get<never, LoginResult>('/auth/me')
}

export function logout() {
  return request.post<never, void>('/auth/logout')
}

export function changePassword(payload: ChangePasswordPayload) {
  return request.put<never, void>('/auth/password', payload)
}

export function ping() {
  return request.get<never, Record<string, unknown>>('/ping')
}
