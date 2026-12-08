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

export interface QuestionOption {
  id: string
  text: string
}

export interface StudentQuestion {
  questionId: number
  qtype: string
  typeLabel: string
  stem: string
  options: QuestionOption[]
  score: number
  sortOrder: number
}

export interface StudentPaper {
  examId: number
  title: string
  mode: string
  count: number
  totalScore: number
  items: StudentQuestion[]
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

export function studentPaper() {
  return request.get<never, StudentPaper>('/student/questions')
}

export function studentAnswers() {
  return request.get<never, { answers: Record<string, string[]> }>('/student/answers')
}

export function saveAnswer(questionId: number, answers: string[]) {
  return request.put<never, void>(`/student/answers/${questionId}`, { answers })
}

export function submitPaper() {
  return request.post<
    never,
    { submitted: boolean; alreadySubmitted: boolean; submittedAt: string }
  >('/student/submit')
}
