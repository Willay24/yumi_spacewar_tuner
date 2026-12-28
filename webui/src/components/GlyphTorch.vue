<script setup lang="ts">
import { onMounted } from 'vue'
import { glyph, loadGlyph, applyGlyph, toggleGlyph } from '@/utils/glyph'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'
import GlyphFill from '@/components/GlyphFill.vue'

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
      <GlyphFill />
      <div class="row control">
        <div class="bhead">
          <span><span class="title">Brightness</span><span class="sub">{{ glyph.level }}%</span></span>
          <div class="buttons">
            <button type="button" class="btn outlined" :disabled="!glyph.ready || glyph.level <= 1" aria-label="Lower Glyph brightness" @click="step(-10)"><Icon name="remove" :size="18" />Lower</button>
            <button type="button" class="btn outlined" :disabled="!glyph.ready || glyph.level >= 100" aria-label="Raise Glyph brightness" @click="step(10)"><Icon name="add" :size="18" />Higher</button>
          </div>
        </div>
        <input v-model.number="glyph.level" class="thin" type="range" min="1" max="100" aria-label="Glyph brightness"
          :disabled="!glyph.ready" :style="{ '--p': glyph.level + '%' }" @input="applyGlyph">
      </div>
    </div>
  </section>
</template>

<style scoped>
.control { flex-direction: column; align-items: stretch; gap: 10px; padding-block: 16px; }
.bhead { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 8px; }
.bhead .title, .bhead .sub { display: block; }
.buttons { display: flex; gap: 8px; }
.thin { appearance: none; width: 100%; height: 28px; margin: 0; background: transparent; }
.thin::-webkit-slider-runnable-track { height: 4px; border-radius: 2px; background: linear-gradient(to right, var(--md-primary) var(--p), var(--md-secondary-container) var(--p)); }
.thin::-webkit-slider-thumb { appearance: none; width: 4px; height: 20px; margin-top: -8px; border-radius: 2px; background: var(--md-primary); box-shadow: 0 0 0 4px var(--md-surface-container, transparent); }
.locked { opacity: .42; filter: grayscale(1); }
</style>
