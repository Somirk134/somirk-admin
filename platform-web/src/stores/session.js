import { defineStore } from 'pinia';
import { ref } from 'vue';
import { api } from '@/api/client';
export const useSessionStore = defineStore('session', () => {
    const session = ref(null);
    async function load() { session.value = await api('/api/v1/session'); return session.value; }
    function can(permission) { return session.value?.permissions.includes(permission) ?? false; }
    return { session, load, can };
});
