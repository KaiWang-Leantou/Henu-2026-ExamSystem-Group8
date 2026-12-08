import request from './request'

export interface PageResult<T> {
  total: number
  records: T[]
}

export interface TeacherVO {
  id: number
  tname: string
  tfullname: string
  admin: boolean
  mustChangePass: boolean
  createdAt: string
}

export interface PasswordResetResult {
  id: number
  tname: string
  initialPassword: string
}

export interface ConfigItem {
  key: string
  value: string
  label: string
  type: 'boolean' | 'select' | 'number'
  options: string
}

export interface AuditLog {
  id: number
  actorId: number | null
  actorRole: string | null
  action: string
  target: string | null
  detail: string | null
  ip: string | null
  createdAt: string
}

export function teacherPage(params: { page: number; size: number; keyword?: string }) {
  return request.get<never, PageResult<TeacherVO>>('/admin/teachers', { params })
}

export function teacherCreate(payload: { tname: string; tfullname: string; admin: boolean }) {
  return request.post<never, PasswordResetResult>('/admin/teachers', payload)
}

export function teacherUpdate(id: number, payload: { tfullname: string; admin: boolean }) {
  return request.put<never, void>(`/admin/teachers/${id}`, payload)
}

export function teacherDelete(id: number) {
  return request.delete<never, void>(`/admin/teachers/${id}`)
}

export function teacherResetPassword(id: number) {
  return request.post<never, PasswordResetResult>(`/admin/teachers/${id}/password/reset`)
}

export function configList() {
  return request.get<never, ConfigItem[]>('/admin/config')
}

export function configUpdate(values: Record<string, string>) {
  return request.put<never, void>('/admin/config', values)
}

export function auditPage(params: { page: number; size: number; action?: string }) {
  return request.get<never, PageResult<AuditLog>>('/admin/audit', { params })
}
