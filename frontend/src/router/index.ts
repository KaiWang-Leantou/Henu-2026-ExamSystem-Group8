import { createRouter, createWebHistory } from 'vue-router'
import { me } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/login' },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true }
    },
    {
      path: '/home',
      name: 'home',
      component: () => import('@/views/HomeView.vue')
    },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { roles: ['ADMIN'] },
      children: [
        { path: '', redirect: '/admin/teachers' },
        {
          path: 'dashboard',
          name: 'admin-dashboard',
          component: () => import('@/views/teacher/DashboardView.vue'),
          meta: { title: '数据看板', roles: ['ADMIN'] }
        },
        {
          path: 'teachers',
          name: 'admin-teachers',
          component: () => import('@/views/admin/TeacherManageView.vue'),
          meta: { title: '教师管理', roles: ['ADMIN'] }
        },
        {
          path: 'config',
          name: 'admin-config',
          component: () => import('@/views/admin/ConfigView.vue'),
          meta: { title: '系统配置', roles: ['ADMIN'] }
        },
        {
          path: 'audit',
          name: 'admin-audit',
          component: () => import('@/views/admin/AuditView.vue'),
          meta: { title: '审计日志', roles: ['ADMIN'] }
        }
      ]
    },
    {
      path: '/teacher',
      component: () => import('@/layouts/TeacherLayout.vue'),
      meta: { roles: ['TEACHER', 'ADMIN'] },
      children: [
        { path: '', redirect: '/teacher/exams' },
        {
          path: 'exams',
          name: 'teacher-exams',
          component: () => import('@/views/teacher/ExamListView.vue'),
          meta: { title: '考试管理', roles: ['TEACHER', 'ADMIN'] }
        },
        {
          path: 'exams/:id',
          name: 'teacher-exam-detail',
          component: () => import('@/views/teacher/ExamDetailView.vue'),
          meta: { title: '考试详情', roles: ['TEACHER', 'ADMIN'] }
        },
        {
          path: 'dashboard',
          name: 'teacher-dashboard',
          component: () => import('@/views/teacher/DashboardView.vue'),
          meta: { title: '数据看板', roles: ['TEACHER', 'ADMIN'] }
        },
        {
          path: 'bank',
          name: 'teacher-bank',
          component: () => import('@/views/teacher/QuestionBankView.vue'),
          meta: { title: '题库管理', roles: ['TEACHER', 'ADMIN'] }
        }
      ]
    },    {
      path: '/student',
      component: () => import('@/layouts/StudentLayout.vue'),
      meta: { roles: ['STUDENT'] },
      children: [
        { path: '', redirect: '/student/exam' },
        {
          path: 'exam',
          name: 'student-exam',
          component: () => import('@/views/student/ExamView.vue'),
          meta: { title: '我的考试', roles: ['STUDENT'] }
        },
        {
          path: 'result',
          name: 'student-result',
          component: () => import('@/views/student/ResultView.vue'),
          meta: { title: '我的成绩', roles: ['STUDENT'] }
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { public: true }
    }
  ]
})

/**
 * 路由守卫：会话恢复 + 角色校验。
 */
router.beforeEach(async (to) => {
  if (to.meta.public) {
    return true
  }
  const user = useUserStore()
  if (!user.role) {
    try {
      const current = await me()
      user.setUser(current.role, current.id, current.name, current.fullName, current.mustChangePass)
    } catch {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
  }
  const roles = to.meta.roles as string[] | undefined
  if (roles && (!user.role || !roles.includes(user.role))) {
    return { name: 'home' }
  }
  return true
})

export default router
