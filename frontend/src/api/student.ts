import request from './request'

export interface StudentExamInfo {
  examId: number
  title: string
  mode: string
  startTime: string
  endTime: string
  remainSeconds: number
  sno: string
  sname: string
  sclass: string | null
  seatNo: string | null
  status: string
  paperUploaded: boolean
}

export interface StudentFile {
  id: number
  name: string
  size: number
  uploadedAt: string
}

export interface UploadResult {
  id: number
  name: string
  size: number
  uploadedAt: string
}

export function currentExam() {
  return request.get<never, StudentExamInfo>('/student/exam')
}

export function myFiles() {
  return request.get<never, { total: number; items: StudentFile[] }>('/student/files')
}

export function uploadAnswer(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<never, UploadResult>('/student/upload', form)
}
