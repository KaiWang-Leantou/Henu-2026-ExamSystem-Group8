import request from './request'

export interface DashboardSummary {
  examCount: number
  runningCount: number
  pendingCount: number
  participantCount: number
  submittedCount: number
  submitRate: number
  gradedCount: number
  avgScore: number
  passRate: number
}

export interface TrendRow {
  date: string
  exams: number
  students: number
}

export interface DistRow {
  range: string
  count: number
}

export interface ClassAvgRow {
  sclass: string
  avg: number
  count: number
}

export interface RecentExam {
  id: number
  title: string
  mode: string
  status: string
  studentCount: number
  startTime: string | null
}

export interface DashboardData {
  summary: DashboardSummary
  trend: TrendRow[]
  distribution: DistRow[]
  classAvg: ClassAvgRow[]
  classes: string[]
  recent: RecentExam[]
}

export function dashboard(params: { days: number; sclass?: string }) {
  return request.get<never, DashboardData>('/teacher/dashboard', { params })
}
