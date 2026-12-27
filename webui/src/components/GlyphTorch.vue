<script setup lang="ts">
import { onMounted } from 'vue'
import { glyph, loadGlyph, applyGlyph, toggleGlyph } from '@/utils/glyph'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'
import Slider from '@/components/md/Slider.vue'

const step = (by: number) => {
  glyph.level = Math.min(100, Math.max(1, glyph.level + by))
  applyGlyph()
}

onMounted(loadGlyph)
</script>

<template>
  <section>
    <h2 class="section-title">Glyph Torch</h2>
    <div class="group" :class="{ locked: !glyph.ready }" :inert="!glyph.ready">
      <div class="row">
        <Icon name="flashlight" />
        <span class="grow"><span class="title">Glyph torch</span><span class="sub" aria-live="polite">{{ glyph.message }}</span></span>
        <Switch :model-value="glyph.on" label="Glyph torch" :disabled="!glyph.ready" @update:model-value="toggleGlyph" />
      </div>
      <div class="row control">
        <div class="head"><span class="title">Fill</span><span class="sub">{{ glyph.fill }}%</span></div>
        <div class="fill">
          <span class="sub">Min</span>
          <div class="capsule" :style="{ '--f': glyph.fill / 100 }">
            <div class="bar" />
            <div class="knob" />
            <input v-model.number="glyph.fill" type="range" min="1" max="100" aria-label="Glyph fill" aria-orientation="vertical"
              :disabled="!glyph.ready" @input="applyGlyph">
          </div>
          <span class="sub">Max</span>
        </div>
      </div>
      <div class="row control">
        <div class="head"><span class="title">Brightness</span><span class="sub">{{ glyph.level }}%</span></div>
        <Slider v-model="glyph.level" :min="1" :max="100" label="Glyph brightness" :disabled="!glyph.ready" @update:model-value="applyGlyph" />
        <div class="buttons">
          <button type="button" class="btn outlined" :disabled="!glyph.ready || glyph.level <= 1" aria-label="Lower Glyph brightness" @click="step(-10)"><Icon name="remove" :size="18" />Lower</button>
          <button type="button" class="btn outlined" :disabled="!glyph.ready || glyph.level >= 100" aria-label="Raise Glyph brightness" @click="step(10)"><Icon name="add" :size="18" />Higher</button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.control { flex-direction: column; align-items: stretch; gap: 10px; padding-block: 16px; }
.buttons { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.fill { display: flex; justify-content: center; align-items: flex-end; gap: 20px; }
.capsule { position: relative; width: 48px; height: 220px; border-radius: 24px; background: var(--md-secondary-container); }
.bar { position: absolute; inset: auto 6px 6px; height: calc(var(--f) * (100% - 12px)); border-radius: 18px; background: var(--md-primary); }
.knob { position: absolute; left: 6px; bottom: calc(6px + var(--f) * (100% - 48px)); width: 36px; height: 36px; border-radius: 50%; background: var(--md-on-surface-variant); }
.capsule input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; writing-mode: vertical-lr; direction: rtl; touch-action: none; }
.capsule:focus-within { box-shadow: 0 0 0 3px var(--md-primary-container); }
.locked { opacity: .42; filter: grayscale(1); }
</style>
