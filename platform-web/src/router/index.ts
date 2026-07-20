import { createRouter, createWebHistory, type Router } from 'vue-router'
import PlatformLayout from '@/layouts/PlatformLayout.vue'
import { buildChildRoutes } from '@/router/dynamic'
import type { NavigationItem } from '@/types/navigation'

const SHELL_ROUTE_NAME = 'platform-shell'
let dynamicRoutesReady = false

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/',
      name: SHELL_ROUTE_NAME,
      component: PlatformLayout,
      children: [
        {
          path: 'profile',
          name: 'profile',
          component: () => import('@/views/ProfileView.vue'),
          meta: { title: '个人中心' }
        }
      ]
    }
  ]
})

export async function ensureNavigationRoutes(items: NavigationItem[]) {
  if (dynamicRoutesReady) return
  const childRoutes = buildChildRoutes(items)
  for (const route of childRoutes) {
    router.addRoute(SHELL_ROUTE_NAME, route)
  }
  if (!router.hasRoute('navigation-fallback')) {
    router.addRoute(SHELL_ROUTE_NAME, {
      path: ':pathMatch(.*)*',
      name: 'navigation-fallback',
      component: () => import('@/views/DynamicPlaceholderView.vue')
    })
  }
  dynamicRoutesReady = true
}

export function resetNavigationRoutes(currentRouter: Router = router) {
  const shell = currentRouter.getRoutes().find(route => route.name === SHELL_ROUTE_NAME)
  shell?.children?.slice().forEach(child => {
    if (child.name) currentRouter.removeRoute(child.name)
  })
  dynamicRoutesReady = false
}

router.beforeEach(async to => {
  if (to.path === '/login') return true

  const { useSessionStore } = await import('@/stores/session')
  const sessionStore = useSessionStore()
  try {
    await sessionStore.load()
  } catch {
    resetNavigationRoutes()
    return '/login'
  }

  const { usePermissionStore } = await import('@/stores/permission')
  const permissionStore = usePermissionStore()
  if (!permissionStore.loaded) {
    await permissionStore.load()
  }

  const { useNavigationStore } = await import('@/stores/navigation')
  const navigationStore = useNavigationStore()
  if (!navigationStore.loaded) {
    const items = await navigationStore.load()
    resetNavigationRoutes()
    await ensureNavigationRoutes(items)
    return to.fullPath
  }

  const required = to.meta.permission as string | undefined
  if (required && !permissionStore.can(required)) {
    return '/'
  }

  return true
})

router.onError((error) => {
  console.error('[router]', error)
})

export default router
