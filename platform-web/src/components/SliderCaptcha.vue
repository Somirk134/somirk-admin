<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { NIcon } from 'naive-ui'
import { RefreshOutline } from '@vicons/ionicons5'

const props = withDefaults(defineProps<{
  background: string
  piece: string
  /** 拼图块在设计稿中的 top（px） */
  pieceY?: number
  loading?: boolean
  designWidth?: number
  designHeight?: number
  /** 拼图块设计稿尺寸（与后端 pieceSize + pad*2 一致） */
  designPieceSize?: number
}>(), {
  pieceY: 40,
  designWidth: 320,
  designHeight: 160,
  designPieceSize: 68
})

const emit = defineEmits<{
  refresh: []
  /** 拖动过程中实时位置（仅更新坐标，不表示验证完成） */
  change: [value: number]
  /** 松手后最终位置 */
  confirm: [value: number]
}>()

const dragging = ref(false)
const offsetX = ref(0)
const shake = ref(false)
const trackRef = ref<HTMLElement | null>(null)
const stageRef = ref<HTMLElement | null>(null)
const stageWidth = ref(props.designWidth)

const scale = computed(() => stageWidth.value / props.designWidth)
const pieceBox = computed(() => props.designPieceSize * scale.value)

const maxOffset = computed(() => Math.max(0, stageWidth.value - pieceBox.value))

const pieceLeft = computed(() => `${offsetX.value}px`)
const pieceTop = computed(() => {
  const y = (props.pieceY / props.designHeight) * (stageWidth.value * props.designHeight / props.designWidth)
  return `${Math.max(0, y)}px`
})
const pieceSizeStyle = computed(() => ({
  width: `${pieceBox.value}px`,
  height: `${pieceBox.value}px`
}))
const progressWidth = computed(() => `${offsetX.value + pieceBox.value / 2}px`)
const handleSize = computed(() => Math.max(36, Math.min(42, pieceBox.value * 0.7)))

const hintText = computed(() => {
  if (props.loading) return '验证中…'
  if (dragging.value) return '对准缺口后松开'
  if (offsetX.value > 8) return '松手开始校验'
  return '拖动滑块完成拼图'
})

watch(
  () => [props.background, props.piece, props.pieceY],
  () => {
    offsetX.value = 0
    shake.value = false
    emit('change', 0)
    measureStage()
  }
)

function measureStage() {
  if (stageRef.value) {
    stageWidth.value = stageRef.value.clientWidth || props.designWidth
  }
}

function designXFromOffset(px: number) {
  return Math.round((px / stageWidth.value) * props.designWidth)
}

function clamp(value: number) {
  return Math.min(Math.max(value, 0), maxOffset.value)
}

function onPointerDown(event: PointerEvent) {
  if (props.loading || !props.background) return
  measureStage()
  dragging.value = true
  ;(event.currentTarget as HTMLElement).setPointerCapture(event.pointerId)
}

function onPointerMove(event: PointerEvent) {
  if (!dragging.value || !trackRef.value) return
  const rect = trackRef.value.getBoundingClientRect()
  const next = clamp(event.clientX - rect.left - pieceBox.value / 2)
  offsetX.value = next
  emit('change', designXFromOffset(next))
}

function onPointerUp(event: PointerEvent) {
  if (!dragging.value || props.loading) return
  dragging.value = false
  try {
    ;(event.currentTarget as HTMLElement).releasePointerCapture(event.pointerId)
  } catch {
    // ignore
  }
  const value = designXFromOffset(offsetX.value)
  emit('change', value)
  emit('confirm', value)
}

function failShake() {
  shake.value = true
  window.setTimeout(() => {
    shake.value = false
    offsetX.value = 0
    emit('change', 0)
  }, 280)
}

function reset() {
  offsetX.value = 0
  shake.value = false
  emit('change', 0)
}

function refresh() {
  reset()
  emit('refresh')
}

defineExpose({ reset, failShake })

onMounted(() => {
  measureStage()
  window.addEventListener('resize', measureStage)
})

onBeforeUnmount(() => {
  dragging.value = false
  window.removeEventListener('resize', measureStage)
})
</script>

<template>
  <div class="puzzle-captcha" :class="{ 'is-shake': shake, 'is-loading': loading }">
    <div ref="stageRef" class="puzzle-stage">
      <img
        v-if="background"
        :src="background"
        alt="拼图背景"
        class="puzzle-bg"
        draggable="false"
        @load="measureStage"
      />
      <div v-else class="puzzle-bg puzzle-bg--empty">{{ loading ? '加载中…' : '点击刷新' }}</div>

      <img
        v-if="piece && background"
        :src="piece"
        alt="拼图块"
        class="puzzle-piece"
        :style="{ left: pieceLeft, top: pieceTop, ...pieceSizeStyle }"
        draggable="false"
      />

      <button type="button" class="puzzle-refresh" title="刷新验证码" :disabled="loading" @click="refresh">
        <NIcon size="16"><RefreshOutline /></NIcon>
      </button>
    </div>

    <div
      ref="trackRef"
      class="puzzle-track"
      :class="{ 'is-dragging': dragging, 'is-active': offsetX > 4 }"
    >
      <div class="puzzle-track__progress" :style="{ width: progressWidth }" />
      <div class="puzzle-track__hint" :class="{ 'is-hidden': offsetX > 24 }">{{ hintText }}</div>
      <div
        class="puzzle-handle"
        :class="{ 'is-dragging': dragging }"
        :style="{
          left: pieceLeft,
          width: `${handleSize}px`,
          height: `${handleSize}px`
        }"
        @pointerdown="onPointerDown"
        @pointermove="onPointerMove"
        @pointerup="onPointerUp"
        @pointercancel="onPointerUp"
      >
        <span class="puzzle-handle__arrows">≫</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.puzzle-captcha {
  width: 100%;
  user-select: none;
}

.puzzle-captcha.is-loading {
  opacity: 0.72;
  pointer-events: none;
}

.puzzle-stage {
  position: relative;
  width: 100%;
  aspect-ratio: 320 / 160;
  border-radius: 12px;
  overflow: hidden;
  background: linear-gradient(135deg, #e5e7eb, #f3f4f6);
  border: 1px solid #e5e7eb;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.6);
}

.puzzle-bg {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: fill;
  pointer-events: none;
}

.puzzle-bg--empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 13px;
}

.puzzle-piece {
  position: absolute;
  object-fit: fill;
  filter: drop-shadow(0 4px 10px rgba(15, 23, 42, 0.45));
  pointer-events: none;
  z-index: 2;
}

.puzzle-refresh {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 3;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 8px;
  background: rgba(17, 24, 39, 0.48);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  backdrop-filter: blur(4px);
  transition: background 0.15s;
}

.puzzle-refresh:hover {
  background: rgba(17, 24, 39, 0.7);
}

.puzzle-refresh:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.puzzle-track {
  position: relative;
  margin-top: 12px;
  height: 44px;
  border-radius: 22px;
  background: #f3f4f6;
  border: 1px solid #e5e7eb;
  overflow: hidden;
}

.puzzle-track.is-active {
  border-color: #bfdbfe;
}

.puzzle-track__progress {
  position: absolute;
  inset: 0 auto 0 0;
  background: linear-gradient(90deg, rgba(37, 99, 235, 0.28), rgba(37, 99, 235, 0.1));
  pointer-events: none;
  transition: background 0.15s;
}

.puzzle-track.is-dragging .puzzle-track__progress {
  background: linear-gradient(90deg, rgba(37, 99, 235, 0.38), rgba(37, 99, 235, 0.14));
}

.puzzle-track__hint {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 13px;
  pointer-events: none;
  z-index: 1;
  padding: 0 52px;
  text-align: center;
  transition: opacity 0.15s;
}

.puzzle-track__hint.is-hidden {
  opacity: 0;
}

.puzzle-handle {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  border-radius: 50%;
  background: linear-gradient(180deg, #fff, #f8fafc);
  border: 1px solid #dbeafe;
  box-shadow: 0 2px 10px rgba(37, 99, 235, 0.18), 0 1px 2px rgba(15, 23, 42, 0.08);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  z-index: 2;
  color: #2563eb;
  touch-action: none;
  transition: border-color 0.15s, color 0.15s, box-shadow 0.15s;
}

.puzzle-handle.is-dragging {
  cursor: grabbing;
  border-color: #93c5fd;
  color: #1d4ed8;
  box-shadow: 0 4px 14px rgba(37, 99, 235, 0.28);
}

.puzzle-handle__arrows {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -2px;
  transform: translateX(1px);
}

.is-shake .puzzle-handle {
  animation: puzzle-shake 0.28s ease;
}

@keyframes puzzle-shake {
  0%,
  100% {
    transform: translateY(-50%) translateX(0);
  }
  25% {
    transform: translateY(-50%) translateX(-5px);
  }
  75% {
    transform: translateY(-50%) translateX(5px);
  }
}
</style>
