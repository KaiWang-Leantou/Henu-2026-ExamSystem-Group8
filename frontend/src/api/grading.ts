import request from './request'

export interface PendingRow {
  studentId: number
  sno: string
  sname: string
  questionId: number
  qtype: string
  stem: string
  maxScore: number
  answer: string
}

export interface ScoreRow {
  studentId: number
  sno: string
  sname: string
  status: string
  totalScore: number
  submittedAt: string | null
  gradedAt: string | null
}

export interface ScoresResult {
  meta: { fullScore: number; published: boolean }
  rows: ScoreRow[]
}

export function autoGrade(examId: number) {
  return request.post<never, { gradedItems: number; students: number; pending: number }>(
    `/teacher/exams/${examId}/grade/auto`
  )
}

export function pendingList(examId: number) {
  return request.get<never, PendingRow[]>(`/teacher/exams/${examId}/grade/pending`)
}

export function gradeOne(
  examId: number,
  studentId: number,
  questionId: number,
  score: number,
  comment?: string
) {
  return request.put<never, void>(
    `/teacher/exams/${examId}/grade/${studentId}/${questionId}`,
    { score: String(score), comment }
  )
}

export function scores(examId: number) {
  return request.get<never, ScoresResult>(`/teacher/exams/${examId}/scores`)
}

export function setTotalScore(examId: number, studentId: number, totalScore: number) {
  return request.put<never, void>(`/teacher/exams/${examId}/scores/${studentId}`, {
    totalScore: String(totalScore)
  })
}

export function publish(examId: number) {
  return request.post<never, void>(`/teacher/exams/${examId}/publish`)
}

export function studentResult() {
  return request.get<
    never,
    {
      examId: number
      title: string
      sno: string
      sname: string
      totalScore: number | null
      fullScore: number
      submittedAt: string | null
      published: boolean
    }
  >('/student/result')
}
