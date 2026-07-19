import { onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useSessionStore } from '@/stores/session';
import { useThemeStore } from '@/stores/theme';
import CommandPalette from '@/components/CommandPalette.vue';
const router = useRouter();
const session = useSessionStore();
const theme = useThemeStore();
const paletteOpen = ref(false);
const onKeydown = (event) => {
    if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        paletteOpen.value = !paletteOpen.value;
    }
};
onMounted(() => addEventListener('keydown', onKeydown));
onBeforeUnmount(() => removeEventListener('keydown', onKeydown));
const __VLS_ctx = {
    ...{},
    ...{},
};
let __VLS_components;
let __VLS_intrinsics;
let __VLS_directives;
__VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
    ...{ class: "shell" },
});
/** @type {__VLS_StyleScopedClasses['shell']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.aside, __VLS_intrinsics.aside)({
    ...{ class: "sidebar" },
});
/** @type {__VLS_StyleScopedClasses['sidebar']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
    ...{ onClick: (...[$event]) => {
            return (__VLS_ctx.router.push('/'));
            // @ts-ignore
            [router,];
        } },
    ...{ class: "brand focus-ring" },
    'aria-label': "返回工作台",
});
/** @type {__VLS_StyleScopedClasses['brand']} */ ;
/** @type {__VLS_StyleScopedClasses['focus-ring']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({});
__VLS_asFunctionalElement1(__VLS_intrinsics.nav, __VLS_intrinsics.nav)({
    'aria-label': "主导航",
});
let __VLS_0;
/** @ts-ignore @type { | typeof __VLS_components.RouterLink | typeof __VLS_components.RouterLink} */
RouterLink;
// @ts-ignore
const __VLS_1 = __VLS_asFunctionalComponent1(__VLS_0, new __VLS_0({
    to: "/",
    ...{ class: "nav-item" },
    title: "工作台",
}));
const __VLS_2 = __VLS_1({
    to: "/",
    ...{ class: "nav-item" },
    title: "工作台",
}, ...__VLS_functionalComponentArgsRest(__VLS_1));
/** @type {__VLS_StyleScopedClasses['nav-item']} */ ;
const { default: __VLS_5 } = __VLS_3.slots;
__VLS_asFunctionalElement1(__VLS_intrinsics.i)({
    ...{ class: "i-carbon-dashboard" },
});
/** @type {__VLS_StyleScopedClasses['i-carbon-dashboard']} */ ;
// @ts-ignore
[];
var __VLS_3;
if (__VLS_ctx.session.can('platform:plugin:manage')) {
    let __VLS_6;
    /** @ts-ignore @type { | typeof __VLS_components.RouterLink | typeof __VLS_components.RouterLink} */
    RouterLink;
    // @ts-ignore
    const __VLS_7 = __VLS_asFunctionalComponent1(__VLS_6, new __VLS_6({
        to: "/plugins",
        ...{ class: "nav-item" },
        title: "插件中心",
    }));
    const __VLS_8 = __VLS_7({
        to: "/plugins",
        ...{ class: "nav-item" },
        title: "插件中心",
    }, ...__VLS_functionalComponentArgsRest(__VLS_7));
    /** @type {__VLS_StyleScopedClasses['nav-item']} */ ;
    const { default: __VLS_11 } = __VLS_9.slots;
    __VLS_asFunctionalElement1(__VLS_intrinsics.i)({
        ...{ class: "i-carbon-plug" },
    });
    /** @type {__VLS_StyleScopedClasses['i-carbon-plug']} */ ;
    // @ts-ignore
    [session,];
    var __VLS_9;
}
__VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
    ...{ class: "sidebar-bottom" },
});
/** @type {__VLS_StyleScopedClasses['sidebar-bottom']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
    ...{ onClick: (__VLS_ctx.theme.cycle) },
    ...{ class: "nav-item focus-ring" },
    title: "切换主题",
});
/** @type {__VLS_StyleScopedClasses['nav-item']} */ ;
/** @type {__VLS_StyleScopedClasses['focus-ring']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.i)({
    ...{ class: "i-carbon-sun" },
});
/** @type {__VLS_StyleScopedClasses['i-carbon-sun']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
    ...{ class: "avatar focus-ring" },
    title: "个人中心",
});
/** @type {__VLS_StyleScopedClasses['avatar']} */ ;
/** @type {__VLS_StyleScopedClasses['focus-ring']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.main, __VLS_intrinsics.main)({
    ...{ class: "main-area" },
});
/** @type {__VLS_StyleScopedClasses['main-area']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.header, __VLS_intrinsics.header)({
    ...{ class: "topbar" },
});
/** @type {__VLS_StyleScopedClasses['topbar']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
    ...{ onClick: (...[$event]) => {
            return (__VLS_ctx.paletteOpen = true);
            // @ts-ignore
            [theme, paletteOpen,];
        } },
    ...{ class: "command-trigger focus-ring" },
});
/** @type {__VLS_StyleScopedClasses['command-trigger']} */ ;
/** @type {__VLS_StyleScopedClasses['focus-ring']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.i)({
    ...{ class: "i-carbon-search" },
});
/** @type {__VLS_StyleScopedClasses['i-carbon-search']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({});
__VLS_asFunctionalElement1(__VLS_intrinsics.kbd, __VLS_intrinsics.kbd)({});
__VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
    ...{ class: "top-actions" },
});
/** @type {__VLS_StyleScopedClasses['top-actions']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
    ...{ class: "icon-button focus-ring" },
    'aria-label': "通知",
});
/** @type {__VLS_StyleScopedClasses['icon-button']} */ ;
/** @type {__VLS_StyleScopedClasses['focus-ring']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.i)({
    ...{ class: "i-carbon-notification" },
});
/** @type {__VLS_StyleScopedClasses['i-carbon-notification']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({
    ...{ class: "tenant-chip" },
});
/** @type {__VLS_StyleScopedClasses['tenant-chip']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.section, __VLS_intrinsics.section)({
    ...{ class: "page" },
});
/** @type {__VLS_StyleScopedClasses['page']} */ ;
let __VLS_12;
/** @ts-ignore @type { | typeof __VLS_components.RouterView} */
RouterView;
// @ts-ignore
const __VLS_13 = __VLS_asFunctionalComponent1(__VLS_12, new __VLS_12({}));
const __VLS_14 = __VLS_13({}, ...__VLS_functionalComponentArgsRest(__VLS_13));
const __VLS_17 = CommandPalette;
// @ts-ignore
const __VLS_18 = __VLS_asFunctionalComponent1(__VLS_17, new __VLS_17({
    show: (__VLS_ctx.paletteOpen),
}));
const __VLS_19 = __VLS_18({
    show: (__VLS_ctx.paletteOpen),
}, ...__VLS_functionalComponentArgsRest(__VLS_18));
// @ts-ignore
[paletteOpen,];
const __VLS_export = (await import('vue')).defineComponent({});
export default {};
