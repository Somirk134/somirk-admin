import { onMounted, ref } from 'vue';
import { api } from '@/api/client';
const data = ref();
onMounted(async () => { data.value = await api('/api/v1/workbench'); });
const __VLS_ctx = {
    ...{},
    ...{},
};
let __VLS_components;
let __VLS_intrinsics;
let __VLS_directives;
if (__VLS_ctx.data) {
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "content-stack" },
    });
    /** @type {__VLS_StyleScopedClasses['content-stack']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.header, __VLS_intrinsics.header)({
        ...{ class: "page-heading" },
    });
    /** @type {__VLS_StyleScopedClasses['page-heading']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({
        ...{ class: "eyebrow" },
    });
    /** @type {__VLS_StyleScopedClasses['eyebrow']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.h1, __VLS_intrinsics.h1)({});
    (__VLS_ctx.data.greeting);
    __VLS_asFunctionalElement1(__VLS_intrinsics.p, __VLS_intrinsics.p)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
        ...{ class: "secondary-button" },
    });
    /** @type {__VLS_StyleScopedClasses['secondary-button']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "stats-grid" },
    });
    /** @type {__VLS_StyleScopedClasses['stats-grid']} */ ;
    for (const [stat] of __VLS_vFor((__VLS_ctx.data.stats))) {
        __VLS_asFunctionalElement1(__VLS_intrinsics.article, __VLS_intrinsics.article)({
            key: (stat.label),
            ...{ class: "stat-card surface-card" },
        });
        /** @type {__VLS_StyleScopedClasses['stat-card']} */ ;
        /** @type {__VLS_StyleScopedClasses['surface-card']} */ ;
        __VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({});
        (stat.label);
        __VLS_asFunctionalElement1(__VLS_intrinsics.strong, __VLS_intrinsics.strong)({});
        (stat.value);
        __VLS_asFunctionalElement1(__VLS_intrinsics.small, __VLS_intrinsics.small)({});
        (stat.trend);
        // @ts-ignore
        [data, data, data,];
    }
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "widget-grid" },
    });
    /** @type {__VLS_StyleScopedClasses['widget-grid']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.article, __VLS_intrinsics.article)({
        ...{ class: "widget surface-card" },
    });
    /** @type {__VLS_StyleScopedClasses['widget']} */ ;
    /** @type {__VLS_StyleScopedClasses['surface-card']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "widget-title" },
    });
    /** @type {__VLS_StyleScopedClasses['widget-title']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.h3, __VLS_intrinsics.h3)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "quick-actions" },
    });
    /** @type {__VLS_StyleScopedClasses['quick-actions']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.i)({
        ...{ class: "i-carbon-user-follow" },
    });
    /** @type {__VLS_StyleScopedClasses['i-carbon-user-follow']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.i)({
        ...{ class: "i-carbon-add-alt" },
    });
    /** @type {__VLS_StyleScopedClasses['i-carbon-add-alt']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.i)({
        ...{ class: "i-carbon-plug" },
    });
    /** @type {__VLS_StyleScopedClasses['i-carbon-plug']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.article, __VLS_intrinsics.article)({
        ...{ class: "widget activity-widget surface-card" },
    });
    /** @type {__VLS_StyleScopedClasses['widget']} */ ;
    /** @type {__VLS_StyleScopedClasses['activity-widget']} */ ;
    /** @type {__VLS_StyleScopedClasses['surface-card']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "widget-title" },
    });
    /** @type {__VLS_StyleScopedClasses['widget-title']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.h3, __VLS_intrinsics.h3)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.ul, __VLS_intrinsics.ul)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.li, __VLS_intrinsics.li)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({
        ...{ class: "activity-icon" },
    });
    /** @type {__VLS_StyleScopedClasses['activity-icon']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.strong, __VLS_intrinsics.strong)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.p, __VLS_intrinsics.p)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.li, __VLS_intrinsics.li)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({
        ...{ class: "activity-icon violet" },
    });
    /** @type {__VLS_StyleScopedClasses['activity-icon']} */ ;
    /** @type {__VLS_StyleScopedClasses['violet']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.strong, __VLS_intrinsics.strong)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.p, __VLS_intrinsics.p)({});
}
// @ts-ignore
[];
const __VLS_export = (await import('vue')).defineComponent({});
export default {};
