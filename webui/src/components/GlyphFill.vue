<!-- Fill control: drag on the phone or the dotted arc (5% steps), or fine-tune with the small slider (1%) -->
<script setup lang="ts">
import { computed, ref } from 'vue'
import { glyph, applyGlyph } from '@/utils/glyph'
import Slider from '@/components/md/Slider.vue'
import phone from '@/assets/glyph-off.webp'

// Same order and ranges as MAP in scripts/glyph_torch.sh
const strip = Array.from({ length: 8 }, (_, i) => ({ d: `M185 ${703 - i * 11.4}v-11`, from: 45 + i * 45, to: 90 + i * 45 }))
const zones = [
  { d: 'M185 724v3', from: 0, to: 45 },
  ...strip,
  { d: 'M185 571C120 571 60 545 29 495V340', from: 405, to: 550 },
  { d: 'M185 571C250 571 310 545 341 495V383', from: 405, to: 550 },
  { d: 'M29 340V270C60 215 115 184 185 184', from: 550, to: 750 },
  { d: 'M185 184C250 184 300 212 335 255', from: 550, to: 750 },
  { d: 'M248 133L317 49', from: 750, to: 875 },
  { d: 'M106 62C100 36 86 27 66 27C46 27 33 42 33 65V138C33 160 47 174 66 174C90 174 106 158 106 135V117', from: 875, to: 1000 },
]
const lit = (z: { from: number, to: number }) => Math.min(1, Math.max(0, (glyph.fill * 10 - z.from) / (z.to - z.from)))

const dragging = ref(false)
let startY = 0, startFill = 0

function set(v: number) {
  const next = Math.min(100, Math.max(0, Math.round(v / 5) * 5))
  if (next === glyph.fill) return
  glyph.fill = next
  applyGlyph()
}
// The phone drags relative to where the finger landed, so a touch never makes the lights jump
function phoneDown(e: PointerEvent) {
  (e.currentTarget as Element).setPointerCapture(e.pointerId)
  dragging.value = true
  startY = e.clientY
  startFill = glyph.fill
}
function phoneMove(e: PointerEvent) {
  if (!dragging.value) return
  const h = (e.currentTarget as Element).getBoundingClientRect().height
  set(startFill + (startY - e.clientY) / h * 100)
}
function arcMove(e: PointerEvent) {
  if (!dragging.value) return
  const r = (e.currentTarget as Element).getBoundingClientRect()
  set(((e.clientX - r.left) / r.width * 300 - 20) / 260 * 100)
}
function arcDown(e: PointerEvent) {
  (e.currentTarget as Element).setPointerCapture(e.pointerId)
  dragging.value = true
  arcMove(e)
}
const stop = () => { dragging.value = false }

const knob = computed(() => {
  const t = glyph.fill / 100
  return { x: 20 + 260 * t, y: 42 + 110 * t * (1 - t) }
})
</script>

<template>
  <div class="row fill">
    <div class="top">
      <span><span class="title">Fill</span><span class="sub">{{ glyph.fill }}%</span></span>
      <Slider v-model="glyph.fill" class="fine" :min="0" :max="100" label="Glyph fill, fine adjust" @update:model-value="applyGlyph" />
    </div>

    <svg class="phone" :class="{ off: !glyph.on }" viewBox="0 0 370 768" aria-hidden="true"
      @pointerdown="phoneDown" @pointermove="phoneMove" @pointerup="stop" @pointercancel="stop">
      <image :href="phone" width="370" height="768" />
      <path v-for="z in zones" :key="z.d" :d="z.d" class="led" :style="{ opacity: lit(z) }" />
      <circle v-if="glyph.red" cx="324" cy="129" r="9" class="red" />
    </svg>

    <div class="dial">
      <span><b>0%</b><small>Min</small></span>
      <svg viewBox="0 0 300 100" aria-hidden="true" @pointerdown="arcDown" @pointermove="arcMove" @pointerup="stop" @pointercancel="stop">
        <path d="M20 42Q150 97 280 42" class="arc" />
        <g :transform="`translate(${knob.x} ${knob.y})`">
          <circle r="17" class="ring" :class="{ spin: dragging }" />
          <circle r="11" class="knob" />
          <text v-if="dragging" y="-25">{{ glyph.fill }}%</text>
        </g>
      </svg>
      <span><b>100%</b><small>Max</small></span>
    </div>
  </div>
</template>

<style scoped>
.fill { flex-direction: column; align-items: stretch; gap: 12px; padding-block: 16px; }
.top { display: flex; justify-content: space-between; align-items: center; }
.top .title, .top .sub { display: block; }
.fine { width: 45%; }
.phone { width: min(190px, 60%); align-self: center; touch-action: none; }
.led { fill: none; stroke: #fff; stroke-width: 9; stroke-linecap: round; filter: drop-shadow(0 0 5px #fff); }
.off .led { filter: none; }
.off .led, .off .red { fill-opacity: .4; stroke-opacity: .4; }
.red { fill: #ff2a2a; filter: drop-shadow(0 0 8px #ff2a2a); }
.dial { display: flex; align-items: center; gap: 4px; }
.dial span { text-align: center; font-size: 13px; }
.dial small { display: block; opacity: .7; }
.dial svg { flex: 1; touch-action: none; overflow: visible; }
.arc { fill: none; stroke: var(--md-on-surface-variant); stroke-width: 4; stroke-linecap: round; stroke-dasharray: 0 13; }
.knob { fill: var(--md-primary); }
.ring { fill: none; stroke: var(--md-primary); stroke-width: 2; stroke-dasharray: 3 5; }
.spin { animation: spin 2s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
@media (prefers-reduced-motion: reduce) { .spin { animation: none; } }
text { fill: var(--md-primary); font-size: 14px; font-weight: 600; text-anchor: middle; }
</style>
