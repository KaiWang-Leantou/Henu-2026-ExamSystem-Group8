import request from './request'

export type Role = 'admin' | 'teacher' | 'student'

export interface LoginPayload {
  role: Role
  name: string
  password?: string
  examPass?: string
}

export interface LoginResult {
  role: Role
  id: number
  name: string
  fullName?: string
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

export function ping() {
  return request.get<never, Record<string, unknown>>('/ping')
}
