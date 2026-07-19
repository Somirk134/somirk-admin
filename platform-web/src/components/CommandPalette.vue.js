import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
const props = defineProps();
const emit = defineEmits();
const router = useRouter();
const query = ref('');
const commands = [
    { title: '打开工作台', hint: 'Dashboard', path: '/' },
    { title: '管理插件', hint: 'Plugins', path: '/plugins' },
    { title: '查看通知', hint: 'Notifications', path: '/' }
];
const filtered = computed(() => commands.filter(item => `${item.title}${item.hint}`.toLowerCase().includes(query.value.toLowerCase())));
function run(path) { router.push(path); emit('update:show', false); query.value = ''; }
const __VLS_ctx = {
    ...{},
    ...{},
    ...{},
    ...{},
    ...{},
};
let __VLS_components;
let __VLS_intrinsics;
let __VLS_directives;
let __VLS_0;
/** @ts-ignore @type { | typeof __VLS_components.NModal | typeof __VLS_components.NModal} */
NModal;
// @ts-ignore
const __VLS_1 = __VLS_asFunctionalComponent1(__VLS_0, new __VLS_0({
    ...{ 'onUpdate:show': {} },
    show: (props.show),
    maskClosable: (true),
}));
const __VLS_2 = __VLS_1({
    ...{ 'onUpdate:show': {} },
    show: (props.show),
    maskClosable: (true),
}, ...__VLS_functionalComponentArgsRest(__VLS_1));
let __VLS_5;
const __VLS_6 = {
    /** @type {typeof __VLS_5.'update:show'} */
    'onUpdate:show': (...[$event]) => {
        return (__VLS_ctx.emit('update:show', $event));
        // @ts-ignore
        [emit,];
    },
};
var __VLS_7;
const { default: __VLS_8 } = __VLS_3.slots;
__VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
    ...{ class: "command-panel surface-card" },
    role: "dialog",
    'aria-label': "命令面板",
});
/** @type {__VLS_StyleScopedClasses['command-panel']} */ ;
/** @type {__VLS_StyleScopedClasses['surface-card']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
    ...{ class: "command-input" },
});
/** @type {__VLS_StyleScopedClasses['command-input']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.i)({
    ...{ class: "i-carbon-search" },
});
/** @type {__VLS_StyleScopedClasses['i-carbon-search']} */ ;
__VLS_asFunctionalElement1(__VLS_intrinsics.input)({
    autofocus: true,
    placeholder: "输入命令或页面名称…",
});
(__VLS_ctx.query);
__VLS_asFunctionalElement1(__VLS_intrinsics.div, __VLS_intrinsics.div)({
    ...{ class: "command-list" },
});
/** @type {__VLS_StyleScopedClasses['command-list']} */ ;
for (const [item] of __VLS_vFor((__VLS_ctx.filtered))) {
    __VLS_asFunctionalElement1(__VLS_intrinsics.button, __VLS_intrinsics.button)({
        ...{ onClick: (...[$event]) => {
                return (__VLS_ctx.run(item.path));
                // @ts-ignore
                [query, filtered, run,];
            } },
        key: (item.title),
        ...{ class: "command-row focus-ring" },
    });
    /** @type {__VLS_StyleScopedClasses['command-row']} */ ;
    /** @type {__VLS_StyleScopedClasses['focus-ring']} */ ;
    __VLS_asFunctionalElement1(__VLS_intrinsics.span, __VLS_intrinsics.span)({});
    (item.title);
    __VLS_asFunctionalElement1(__VLS_intrinsics.small, __VLS_intrinsics.small)({});
    (item.hint);
    // @ts-ignore
    [];
}
// @ts-ignore
[];
var __VLS_3;
var __VLS_4;
// @ts-ignore
[];
const __VLS_export = (await import('vue')).defineComponent({
    __typeEmits: {},
    __typeProps: {},
});
export default {};
