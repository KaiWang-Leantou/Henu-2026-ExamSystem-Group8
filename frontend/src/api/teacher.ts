import request from './request'
import type { PageResult } from './admin'

export type ExamMode = 'ONLINE' | 'FILE' | 'HYBRID'
export type ExamStatus =
  | 'DRAFT'
  | 'READY'
  | 'RUNNING'
  | 'FINISHED'
  | 'GRADING'
  | 'DONE'
  | 'ARCHIVED'

export interface ExamVO {
  id: number
  title: string
  mode: ExamMode
  modeLabel: string
  status: ExamStatus
  statusLabel: string
  startTime: string
  endTime: string | null
  durationMin: number
  autoStart: boolean
  examPass: string | null
  studentCount: number | null
  createdAt: string
}

export interface ExamStudentVO {
  id: number
  sno: string
  sname: string
  sclass: string | null
  seatNo: string | null
  status: string
  totalScore: number | null
  submittedAt: string | null
}

export interface ExamCreatePayload {
  title: string
  mode: ExamMode
  startTime: string
  durationMin: number
  autoStart: boolean
  examPass?: string
}

export interface ExamUpdatePayload {
  title: string
  startTime: string
  durationMin: number
  autoStart: boolean
  examPass?: string
}

export interface StudentPayload {
  sno?: string
  sname: string
  sclass?: string
  seatNo?: string
}

export interface ImportResult {
  total: number
  inserted: number
  skipped: number
  errors: string[]
}

export function examPage(params: { page: number; size: number; status?: string; keyword?: string }) {
  return request.get<never, PageResult<ExamVO>>('/teacher/exams', { params })
}

export function examGet(id: number) {
  return request.get<never, ExamVO>(`/teacher/exams/${id}`)
}

export function examCreate(payload: ExamCreatePayload) {
  return request.post<never, ExamVO>('/teacher/exams', payload)
}

export function examUpdate(id: number, payload: ExamUpdatePayload) {
  return request.put<never, void>(`/teacher/exams/${id}`, payload)
}

export function examDelete(id: number) {
  return request.delete<never, void>(`/teacher/exams/${id}`)
}

export function examReady(id: number) {
  return request.post<never, void>(`/teacher/exams/${id}/ready`)
}

export function examStart(id: number) {
  return request.post<never, void>(`/teacher/exams/${id}/start`)
}

export function examArchive(id: number) {
  return request.post<never, void>(`/teacher/exams/${id}/archive`)
}

export function examFinish(id: number) {
  return request.post<never, void>(`/teacher/exams/${id}/finish`)
}

export function studentPage(
  examId: number,
  params: { page: number; size: number; keyword?: string }
) {
  return request.get<never, PageResult<ExamStudentVO>>(`/teacher/exams/${examId}/students`, {
    params
  })
}

export function studentAdd(examId: number, payload: StudentPayload) {
  return request.post<never, void>(`/teacher/exams/${examId}/students`, payload)
}

export function studentUpdate(examId: number, sid: number, payload: StudentPayload) {
  return request.put<never, void>(`/teacher/exams/${examId}/students/${sid}`, payload)
}

export function studentDelete(examId: number, sid: number) {
  return request.delete<never, void>(`/teacher/exams/${examId}/students/${sid}`)
}

export function studentImport(examId: number, file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<never, ImportResult>(`/teacher/exams/${examId}/students/import`, form)
}
