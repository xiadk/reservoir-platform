import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { authApi } from '../api'
import LoginView from '../views/LoginView.vue'
import HomeView from '../views/HomeView.vue'
import RecordsView from '../views/RecordsView.vue'
import UsersView from '../views/UsersView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: LoginView },
    { path: '/', name: 'home', component: HomeView, meta: { requiresAuth: true } },
    { path: '/records', name: 'records', component: RecordsView, meta: { requiresAuth: true } },
    { path: '/users', name: 'users', component: UsersView, meta: { requiresAuth: true, requiresAdmin: true } },
  ],
})

// 路由守卫：未登录跳转登录页
router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.token) return { name: 'login' }
  if (to.name === 'login' && auth.token) return { name: 'home' }
  if (to.meta.requiresAdmin && auth.token) {
    // 从 /me 刷新角色，避免本地缓存角色过期
    try {
      const me = await authApi.me()
      auth.setUser({ username: me.username, role: me.role })
      if (me.role !== 'ADMIN') return { name: 'home' }
    } catch (e) {
      if (auth.user?.role !== 'ADMIN') return { name: 'home' }
    }
  }
})

export default router
