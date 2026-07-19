import { createRouter, createWebHistory } from 'vue-router';
import PlatformLayout from '@/layouts/PlatformLayout.vue';
const router = createRouter({
    history: createWebHistory(),
    routes: [
        { path: '/login', component: () => import('@/views/LoginView.vue') },
        {
            path: '/', component: PlatformLayout,
            children: [
                { path: '', component: () => import('@/views/WorkbenchView.vue') },
                { path: 'plugins', component: () => import('@/views/PluginsView.vue') }
            ]
        }
    ]
});
router.beforeEach(async (to) => {
    if (to.path === '/login')
        return true;
    const { useSessionStore } = await import('@/stores/session');
    try {
        await useSessionStore().load();
        return true;
    }
    catch {
        return '/login';
    }
});
export default router;
