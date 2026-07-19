import { onMounted, ref } from 'vue';
import { api } from '@/api/client';
const plugins = ref([]);
const file = ref();
async function load() { plugins.value = await api('/api/v1/plugins'); }
async function install() { if (!file.value)
    return; const body = new FormData(); body.append('file', file.value); await api('/api/v1/plugins/install', { method: 'POST', body }); await load(); }
async function action(id, name) { await api(`/api/v1/plugins/${id}/${name}`, { method: 'POST' }); await load(); }
onMounted(load);
const __VLS_ctx = {
    ...{},
    ...{},
};
let __VLS_components;
let __VLS_intrinsics;
let __VLS_directives;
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
__VLS_asFunctionalElement1(__VLS_intrinsics.p, __VLS_intrinsics.p)({});
__VLS_asFunctionalElement1(__VLS_intrinsics.section, __VLS_intrinsics.section)({
    ...{ class: "upload-card surface-card" },
});
/** @type {__VLS_StyleScopedClasses['upload-card']} */ ;
/** @type {__VLS_StyleScopedClasses['surface-card']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.input)({
    ...{ onChange: (...[$event]) => {
            return (__VLS_ctx.file = $event.target.files?.[0]);
            // @ts-ignore
            [file,];
        } },
    type: "file",
    accept: ".jar,.zip",
});
__VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
    ...{ onClick: (__VLS_ctx.install) },
    ...{ class: "primary-button" },
    disabled: (!__VLS_ctx.file),
});
/** @type {__VLS_StyleScopedClasses['primary-button']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.section, __VLS_intrinsics.section)({
    ...{ class: "plugin-list surface-card" },
});
/** @type {__VLS_StyleScopedClasses['plugin-list']} */ ;
/** @type {__VLS_StyleScopedClasses['surface-card']} */ ;
if (!__VLS_ctx.plugins.length) {
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "empty-state" },
    });
    /** @type {__VLS_StyleScopedClasses['empty-state']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.i)({
        ...{ class: "i-carbon-plug" },
    });
    /** @type {__VLS_StyleScopedClasses['i-carbon-plug']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.h3, __VLS_intrinsics.h3)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.p, __VLS_intrinsics.p)({});
}
for (const [plugin] of __VLS_vFor((__VLS_ctx.plugins))) {
    __VLS_asFunctionalElement1(__VLS_intrinsics.article, __VLS_intrinsics.article)({
        key: (plugin.id),
        ...{ class: "plugin-row" },
    });
    /** @type {__VLS_StyleScopedClasses['plugin-row']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
        ...{ class: "plugin-logo" },
    });
    /** @type {__VLS_StyleScopedClasses['plugin-logo']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({});
    __VLS_asFunctionalElement1(__VLS_intrinsics.strong, __VLS_intrinsics.strong)({});
    (plugin.id);
    __VLS_asFunctionalElement1(__VLS_intrinsics.p, __VLS_intrinsics.p)({});
    (plugin.provider);
    (plugin.version);
    __VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({
        ...{ class: "status" },
    });
    /** @type {__VLS_StyleScopedClasses['status']} */ ;
    (plugin.state);
    if (plugin.state !== 'STARTED') {
        __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
            ...{ onClick: (...[$event]) => {
                    if (!(plugin.state !== 'STARTED'))
                        throw 0;
                    return (__VLS_ctx.action(plugin.id, 'start'));
                    // @ts-ignore
                    [file, install, plugins, plugins, action,];
                } },
        });
    }
    else {
        __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
            ...{ onClick: (...[$event]) => {
                    if (!!(plugin.state !== 'STARTED'))
                        throw 0;
                    return (__VLS_ctx.action(plugin.id, 'stop'));
                    // @ts-ignore
                    [action,];
                } },
        });
    }
    // @ts-ignore
    [];
}
// @ts-ignore
[];
const __VLS_export = (await import('vue')).defineComponent({});
export default {};
