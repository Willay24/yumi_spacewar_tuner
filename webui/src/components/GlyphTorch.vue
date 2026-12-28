<script setup lang="ts">
import { onMounted } from 'vue'
import { glyph, loadGlyph, applyGlyph, toggleGlyph, toggleRed } from '@/utils/glyph'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'
import Slider from '@/components/md/Slider.vue'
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
      <div class="row">
        <span class="dot" />
        <span class="grow"><span class="title">Red dot</span><span class="sub">Recording light, uses the brightness below</span></span>
        <Switch :model-value="glyph.red" label="Red dot light" :disabled="!glyph.ready" @update:model-value="toggleRed" />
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
.dot { width: 12px; height: 12px; margin: 6px; border-radius: 50%; background: #ff2a2a; }
.locked { opacity: .42; filter: grayscale(1); }
</style>
