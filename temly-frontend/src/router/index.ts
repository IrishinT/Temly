import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useInviteStore } from '@/modules/workspace/stores/invite'
import { useNotificationStore } from '@/common/stores/notification'
import { i18n } from '@/common/locales'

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
      path: '/verify-email',
      name: 'verify-email',
      component: () => import('@/modules/auth/VerifyEmailView.vue')
    },
    {
      // Без компонента: guard ниже сохраняет токен и перенаправляет до отрисовки
      path: '/invite',
      name: 'invite',
      component: { render: () => null }
    },
    {
      path: '/forgot-password',
      name: 'forgot-password',
      component: () => import('@/modules/auth/ForgotPasswordView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/reset-password',
      name: 'reset-password',
      component: () => import('@/modules/auth/ResetPasswordView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('@/modules/profile/ProfileView.vue'),
      meta: { requiresAuth: true }
    },
    ...(import.meta.env.DEV ? [{
      path: '/ui-kit',
      name: 'ui-kit',
      component: () => import('@/modules/ui-kit/UiKitView.vue')
    }] : []),
    {
      path: '/cancel-account-closure',
      name: 'cancel-account-closure',
      component: () => import('@/modules/profile/CancelAccountClosureView.vue')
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
      path: '/workspace/journal',
      name: 'workspace-journal',
      component: () => import('@/modules/workspace/WorkspaceJournalView.vue'),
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
      // Лайв вынесен во вкладку «Сейчас» на странице «Обзор»
      path: '/live',
      redirect: { name: 'dashboard', query: { tab: 'live' } }
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

const pageTitleKeys: Record<string, string> = {
  tracker: 'tracker',
  dashboard: 'dashboard',
  reports: 'reports',
  projects: 'projects',
  team: 'team',
  settings: 'settings',
  'workspace-journal': 'workspaceJournal',
  profile: 'profile',
  login: 'login',
  register: 'register',
  'forgot-password': 'forgotPassword',
  'reset-password': 'resetPassword',
  'verify-email': 'verifyEmail',
  'cancel-account-closure': 'cancelAccountClosure'
}

router.afterEach(to => {
  const key = typeof to.name === 'string' ? pageTitleKeys[to.name] : undefined
  document.title = key ? `${i18n.global.t(`pageTitles.${key}`)} | Temly` : 'Temly'
})

router.beforeEach(async (to, _from, next) => {
  const auth = useAuthStore()

  // Если приложение открылось впервые (F5), проверяем сессию
  if (!auth.isAppInitialized) {
    await auth.initSession()
  }

  if (to.path === '/invite') {
    const token = typeof to.query.token === 'string' ? to.query.token.trim() : ''
    // Гостя отправляем на вход, авторизованного на главную: диалог приглашения покажется сам
    const target = auth.isAuthenticated ? '/' : '/login'
    if (token) {
      useInviteStore().setPendingInvite({ token })
    } else {
      useNotificationStore().error(i18n.global.t('invite.invalidLinkTitle'))
    }
    next(target)
    return
  }

  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    next({ path: '/login', query: to.fullPath !== '/' ? { redirect: to.fullPath } : undefined })
  } else if (to.meta.guestOnly && auth.isAuthenticated) {
    next('/')
  } else {
    next()
  }
})

export default router
