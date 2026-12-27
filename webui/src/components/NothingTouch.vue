<script setup lang="ts">
import { onMounted } from 'vue'
import { touch, loadTouch, scanTouch, applyTouch } from '@/utils/touch'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'
import Slider from '@/components/md/Slider.vue'

const sliders = [
  { key: 'sens', name: 'Sensitivity', max: 4 },
  { key: 'tol', name: 'Touch tolerance', max: 4 },
  { key: 'edge', name: 'Edge filter', max: 3 }
] as const
type Key = typeof sliders[number]['key']

// Put the switch (and the glyph) back if the kernel write fails
const toggle = async (v: boolean) => {
  touch.on = v
  if (!await applyTouch()) touch.on = !v
}
const step = (key: Key, by: number, max: number) => {
  touch[key] = Math.min(max, Math.max(0, touch[key] + by))
  applyTouch()
}

onMounted(loadTouch)
</script>

<template>
  <div class="card quick">
    <Icon :name="touch.linked ? 'touch' : 'touch_off'" :size="30" />
    <div class="grow" aria-live="polite">
      <b>{{ touch.linked ? 'Nothing Touch ready' : 'Nothing Touch locked' }}</b>
      <span>{{ touch.message }}</span>
    </div>
    <button type="button" class="btn filled" :disabled="touch.scanning" @click="scanTouch">{{ touch.scanning ? 'Scanning…' : 'Scan node' }}</button>
  </div>

  <section>
    <h2 class="section-title">Nothing Touch</h2>
    <div class="group" :class="{ locked: !touch.linked }" :inert="!touch.linked">
      <div class="row">
        <Icon name="touch" />
        <span class="grow"><span class="title">Enable Nothing Touch</span><span class="sub">{{ touch.on ? 'On' : 'Off' }}</span></span>
        <Switch :model-value="touch.on" label="Enable Nothing Touch" :disabled="!touch.linked" @update:model-value="toggle" />
      </div>
      <div v-for="s in sliders" :key="s.key" class="row control">
        <div class="head"><span class="title">{{ s.name }}</span><span class="sub">Level {{ touch[s.key] }} of {{ s.max }}</span></div>
        <Slider v-model="touch[s.key]" :max="s.max" :label="s.name" :disabled="!touch.linked || !touch.on" @change="applyTouch" />
        <div class="buttons">
          <button type="button" class="btn outlined" :disabled="!touch.on || touch[s.key] <= 0" :aria-label="'Lower ' + s.name" @click="step(s.key, -1, s.max)"><Icon name="remove" :size="18" />Lower</button>
          <button type="button" class="btn outlined" :disabled="!touch.on || touch[s.key] >= s.max" :aria-label="'Raise ' + s.name" @click="step(s.key, 1, s.max)"><Icon name="add" :size="18" />Higher</button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.quick { display: flex; align-items: center; gap: 14px; }
.quick .grow { flex: 1; min-width: 0; }
.quick b { display: block; font-size: 15px; }
.quick span { font-size: 12px; color: var(--md-on-surface-variant); }
.quick > .md-icon { color: var(--md-primary); }
.control { flex-direction: column; align-items: stretch; gap: 10px; padding-block: 16px; }
.buttons { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.locked { opacity: .42; filter: grayscale(1); }
.group { transition: opacity .5s, filter .5s; }
</style>
