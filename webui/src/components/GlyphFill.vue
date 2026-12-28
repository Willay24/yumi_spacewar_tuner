<!-- Fill control: drag on the phone or the dotted arc (5% steps), or fine-tune with the small slider (1%) -->
<script setup lang="ts">
import { computed, ref } from 'vue'
import { glyph, applyGlyph, toggleRed } from '@/utils/glyph'
import phone from '@/assets/glyph-off.webp'
import GlyphLight from '@/components/GlyphLight.vue'

// Same order and ranges as MAP in scripts/glyph_torch.sh
const strip = Array.from({ length: 8 }, (_, i) => ({ d: `M185 ${703 - i * 11.4}v-11`, from: 45 + i * 45, to: 90 + i * 45 }))
const zones = [
  { d: 'M185 724v3', from: 0, to: 45 },
  ...strip,
  { d: 'M185 571C250 571 310 545 341 495V383', from: 405, to: 500 }, // right
  { d: 'M185 571C120 571 60 545 29 495V420', from: 405, to: 500 }, // bottom left
  { d: 'M60 238C95 200 135 184 185 184C250 184 300 212 335 255', from: 500, to: 750 }, // top
  { d: 'M29 420V270C35 258 45 248 60 238', from: 500, to: 750 }, // left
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
      <input v-model.number="glyph.fill" class="fine" type="range" min="0" max="100" aria-label="Glyph fill, fine adjust"
        :style="{ '--p': glyph.fill + '%' }" @input="applyGlyph">
    </div>

    <button type="button" class="pill" role="switch" :aria-checked="glyph.red" :disabled="!glyph.ready" @click="toggleRed(!glyph.red)">
      <i class="led-dot" />Red-dot indicator<i class="mini" />
    </button>

    <div class="stage">
    <svg class="phone" :class="{ off: !glyph.on }" viewBox="-290 -60 950 905" aria-hidden="true">
      <!-- Faint "drag to fill" guide, behind the phone -->
      <g class="hint">
        <path class="dashes" d="M-27-52C-60-52-85-25-85 10V155C-85 190-60 216-27 216M-27 585C-60 585-85 615-85 650V772C-85 808-60 835-27 835M-10 147A321 321 0 0 0-10 657" />
        <path class="dots" d="M-128 125Q-328 407-128 690" />
        <path class="head" d="M-148 127l20-2 3 20M-148 688l20 2 3-20" />
        <path class="head" d="M-252 507h-28m9-9l-9 9 9 9" />
        <text transform="translate(-260 390) rotate(-90)">DRAG TO FILL</text>
      </g>
      <!-- Soft-edged mask: fades out the metal frame and shadow of the artwork -->
      <mask id="phone-edge" maskUnits="userSpaceOnUse" x="0" y="0" width="370" height="768">
        <rect x="18" y="18" width="334" height="732" rx="42" fill="#fff" style="filter: blur(7px)" />
      </mask>
      <image :href="phone" width="370" height="768" mask="url(#phone-edge)" class="body" />
      <path v-for="z in zones" :key="z.d" :d="z.d" class="led" :style="{ opacity: lit(z) }" />
      <g v-if="glyph.red" class="red">
        <circle cx="324" cy="129" r="22" opacity=".3" />
        <circle cx="324" cy="129" r="10" />
      </g>
      <GlyphLight :fill="glyph.fill" :on="glyph.on" />
    </svg>
    <!-- Drag area covers the guide and the phone; the right side stays free for scrolling -->
    <div class="grab" @pointerdown="phoneDown" @pointermove="phoneMove" @pointerup="stop" @pointercancel="stop" />
    </div>

    <div class="dial">
      <span><b>0%</b><small>Min</small></span>
      <svg viewBox="0 0 300 100" aria-hidden="true" @pointerdown="arcDown" @pointermove="arcMove" @pointerup="stop" @pointercancel="stop">
        <path d="M20 42Q150 97 280 42" class="arc" />
        <g :transform="`translate(${knob.x} ${knob.y})`">
          <circle r="9" class="knob" />
          <text v-if="dragging" y="-18">{{ glyph.fill }}%</text>
        </g>
      </svg>
      <span><b>100%</b><small>Max</small></span>
    </div>
  </div>
</template>

<style scoped>
.fill { flex-direction: column; align-items: stretch; gap: 14px; padding-block: 14px; }
.top { display: flex; justify-content: space-between; align-items: center; }
.top .title, .top .sub { display: block; }
.fine { appearance: none; width: 36%; height: 24px; margin: 0; background: transparent; }
.fine::-webkit-slider-runnable-track { height: 4px; border-radius: 2px; background: linear-gradient(to right, var(--md-on-surface-variant) var(--p), var(--md-secondary-container) var(--p)); }
.fine::-webkit-slider-thumb { appearance: none; width: 14px; height: 14px; margin-top: -5px; border-radius: 50%; background: var(--md-on-surface); }
.hint { opacity: .09; fill: var(--md-on-surface); pointer-events: none; }
.dashes, .dots, .head { fill: none; stroke: var(--md-on-surface); stroke-linecap: round; }
.dashes { stroke-width: 3; stroke-dasharray: 18 16; }
.dots { stroke-width: 7; stroke-dasharray: 0 16; }
.head { stroke-width: 5; }
.hint text { font: 23px ui-monospace, monospace; letter-spacing: 2px; text-anchor: middle; }
.stage { position: relative; }
.phone { display: block; width: 100%; }
.grab { position: absolute; inset: 0 auto 0 0; width: 69.5%; touch-action: none; }
.body { opacity: .65; }
.led { fill: none; stroke: #fff; stroke-width: 8; stroke-linecap: round; filter: drop-shadow(0 0 3px #fff); }
.off .led { filter: none; }
.off .led { fill-opacity: .6; stroke-opacity: .6; }
.red { fill: #ff2a2a; filter: drop-shadow(0 0 6px #ff2a2a); }
.pill { align-self: flex-end; display: flex; align-items: center; gap: 8px; height: 36px; padding: 0 12px; border: 1px solid var(--md-secondary-container); border-radius: 18px; background: transparent; color: var(--md-on-surface); font: inherit; font-size: 13px; }
.led-dot { width: 10px; height: 10px; border-radius: 50%; background: #ff2a2a; box-shadow: 0 0 6px #ff2a2a; }
.mini { position: relative; width: 24px; height: 14px; border-radius: 7px; background: var(--md-secondary-container); }
.mini::after { content: ''; position: absolute; top: 2px; left: 2px; width: 10px; height: 10px; border-radius: 50%; background: var(--md-on-surface-variant); transition: left .15s; }
.pill[aria-checked="true"] .mini { background: #ff2a2a; }
.pill[aria-checked="true"] .mini::after { left: 12px; background: #fff; }
.dial { display: flex; align-items: center; gap: 12px; }
.dial span { flex: none; text-align: center; font-size: 12px; }
.dial b { display: block; font-weight: 500; }
.dial small { display: block; opacity: .6; }
/* width: 0 lets the arc shrink, otherwise its 300px default pushes "Max" off screen */
.dial svg { flex: 1; width: 0; min-width: 0; touch-action: none; overflow: visible; }
.arc { fill: none; stroke: var(--md-on-surface-variant); stroke-width: 3; stroke-linecap: round; stroke-dasharray: 0 11; opacity: .35; }
.knob { fill: var(--md-on-surface-variant); }
text { fill: var(--md-on-surface); font-size: 14px; font-weight: 600; text-anchor: middle; }
</style>
