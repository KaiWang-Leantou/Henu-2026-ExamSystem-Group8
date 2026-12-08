import request from './request'
import type { PageResult } from './admin'

export type QType = 'SINGLE' | 'MULTIPLE' | 'JUDGE' | 'FILL' | 'SHORT' | 'ESSAY'

export interface OptionItem {
  id: string
  text: string
}

export interface QuestionVO {
  id: number
  qtype: QType
  typeLabel: string
  stem: string
  options: OptionItem[]
  answers: string[]
  score: number
  knowledge: string | null
  difficulty: number | null
  examId: number | null
  createdAt: string
}

export interface QuestionSavePayload {
  qtype: QType
  stem: string
  options?: string[]
  answers?: string[]
  score: number
  knowledge?: string
  difficulty?: number
}

export interface PaperItemVO {
  itemId: number
  questionId: number
  qtype: QType
  typeLabel: string
  stem: string
  options: OptionItem[]
  answers: string[]
  score: number
  sortOrder: number
  knowledge: string | null
}

export interface PaperVO {
  count: number
  totalScore: number
  items: PaperItemVO[]
}

export const QUESTION_TYPES: Array<{ value: QType; label: string; objective: boolean }> = [
  { value: 'SINGLE', label: '单选题', objective: true },
  { value: 'MULTIPLE', label: '多选题', objective: true },
  { value: 'JUDGE', label: '判断题', objective: true },
  { value: 'FILL', label: '填空题', objective: true },
  { value: 'SHORT', label: '简答题', objective: false },
  { value: 'ESSAY', label: '论述题', objective: false }
]

export function questionPage(params: {
  page: number
  size: number
  qtype?: string
  keyword?: string
}) {
  return request.get<never, PageResult<QuestionVO>>('/teacher/questions', { params })
}

export function questionCreate(payload: QuestionSavePayload) {
  return request.post<never, QuestionVO>('/teacher/questions', payload)
}

export function questionUpdate(id: number, payload: QuestionSavePayload) {
  return request.put<never, QuestionVO>(`/teacher/questions/${id}`, payload)
}

export function questionDelete(id: number) {
  return request.delete<never, void>(`/teacher/questions/${id}`)
}

export function paperList(examId: number) {
  return request.get<never, PaperVO>(`/teacher/exams/${examId}/questions`)
}

export function paperAddFromBank(examId: number, questionId: number) {
  return request.post<never, void>(`/teacher/exams/${examId}/questions/from-bank`, { questionId })
}

export function paperUpdateItem(examId: number, itemId: number, payload: { score?: number }) {
  return request.put<never, void>(`/teacher/exams/${examId}/questions/items/${itemId}`, null, {
    params: payload
  })
}

export function paperRemoveItem(examId: number, itemId: number) {
  return request.delete<never, void>(`/teacher/exams/${examId}/questions/items/${itemId}`)
}

export function paperMove(examId: number, itemId: number, direction: 'up' | 'down') {
  return request.post<never, void>(
    `/teacher/exams/${examId}/questions/items/${itemId}/move`,
    null,
    { params: { direction } }
  )
}
