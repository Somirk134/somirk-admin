import { createRouter, createWebHistory, type Router } from 'vue-router'
import PlatformLayout from '@/layouts/PlatformLayout.vue'
import { buildStaticViewRoutes, enrichRouteMeta, legacyConfigRedirects } from '@/router/dynamic'
import type { NavigationItem } from '@/types/navigation'

const SHELL_ROUTE_NAME = 'platform-shell'
let dynamicRoutesReady = false
const dynamicRouteNames = new Set<string | symbol>()

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue') },
    {
      path: '/',
      name: SHELL_ROUTE_NAME,
      component: PlatformLayout,
      children: [
        ...buildStaticViewRoutes(),
        {
          path: 'profile',
          name: 'profile',
          component: () => import('@/views/ProfileView.vue'),
          meta: { title: '个人中心' }
        },
        {
          path: 'redirect/:path(.*)',
          name: 'layout-redirect',
          component: () => import('@/views/redirect/RedirectView.vue')
        }
      ]
    }
  ]
})

export async function ensureNavigationRoutes(_items: NavigationItem[]) {
  if (dynamicRoutesReady) return
  for (const route of legacyConfigRedirects()) {
    router.addRoute(SHELL_ROUTE_NAME, route)
    if (route.name) dynamicRouteNames.add(route.name)
  }
  if (!router.hasRoute('navigation-fallback')) {
    router.addRoute(SHELL_ROUTE_NAME, {
      path: ':pathMatch(.*)*',
      name: 'navigation-fallback',
      component: () => import('@/views/DynamicPlaceholderView.vue')
    })
    dynamicRouteNames.add('navigation-fallback')
  }
  dynamicRoutesReady = true
}

export function resetNavigationRoutes(currentRouter: Router = router) {
  dynamicRouteNames.forEach(name => {
    if (currentRouter.hasRoute(name)) currentRouter.removeRoute(name)
  })
  dynamicRouteNames.clear()
  dynamicRoutesReady = false
}

router.beforeEach(async to => {
  if (to.path === '/login' || to.path === '/register') {
    const { useSiteStore } = await import('@/stores/site')
    const siteStore = useSiteStore()
    await siteStore.loadFromConfig()
    document.title = siteStore.siteName
    return true
  }

  const { useSiteStore } = await import('@/stores/site')
  const siteStore = useSiteStore()
  await siteStore.loadFromConfig()

  const title = to.meta.title as string | undefined
  document.title = title ? `${title} - ${siteStore.siteName}` : siteStore.siteName

  const { useSessionStore } = await import('@/stores/session')
  const sessionStore = useSessionStore()
  try {
    if (!sessionStore.session?.authenticated) {
      await sessionStore.load()
    }
  } catch {
    const { useNavigationStore } = await import('@/stores/navigation')
    const { usePermissionStore } = await import('@/stores/permission')
    useNavigationStore().reset()
    usePermissionStore().reset()
    sessionStore.reset()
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

  const meta = enrichRouteMeta(to.path, navigationStore.tree)
  Object.assign(to.meta, meta)

  const required = (to.meta.permission as string | undefined) ?? meta.permission
  if (required && !permissionStore.can(required)) {
    return '/'
  }

  return true
})

router.onError((error) => {
  console.error('[router]', error)
})

export default router
