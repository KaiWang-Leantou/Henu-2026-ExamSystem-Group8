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
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { public: true }
    }
  ]
})

/**
 * 路由守卫：会话恢复。
 * 刷新页面后 Pinia 为空，先问一次后端 /auth/me；失败则回登录页。
 */
router.beforeEach(async (to) => {
  if (to.meta.public) {
    return true
  }
  const user = useUserStore()
  if (user.role) {
    return true
  }
  try {
    const current = await me()
    user.setUser(current.role, current.id, current.name, current.fullName, current.mustChangePass)
    return true
  } catch {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
})

export default router
