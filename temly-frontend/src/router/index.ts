import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/modules/auth/LoginView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/modules/auth/RegisterView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/',
      name: 'tracker',
      component: () => import('@/modules/tracker/TrackerView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/projects',
      name: 'projects',
      component: () => import('@/modules/projects/ProjectsView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/workspace/team',
      name: 'team',
      component: () => import('@/modules/workspace/TeamView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/workspace/settings',
      name: 'settings',
      component: () => import('@/modules/workspace/WorkspaceSettingsView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/reports',
      name: 'reports',
      component: () => import('@/modules/analytics/views/ReportsView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/dashboard',
      name: 'dashboard',
      component: () => import('@/modules/analytics/views/DashboardView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/live',
      name: 'live',
      component: () => import('@/modules/live/LiveView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

router.beforeEach(async (to, _from, next) => {
  const auth = useAuthStore()

  if (auth.token && !auth.user) {
    await auth.fetchUser()
  }

  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    next('/login')
  } else if (to.meta.guestOnly && auth.isAuthenticated) {
    next('/')
  } else {
    next()
  }
})

export default router