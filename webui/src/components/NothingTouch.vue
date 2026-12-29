<script setup lang="ts">
import { onMounted } from 'vue'
import { touch, loadTouch, scanTouch, applyTouch } from '@/utils/touch'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'

const switches = [
  { key: 'glove', name: 'Glove mode', sub: 'Higher sensitivity for gloved fingers' },
  { key: 'charger', name: 'Charger noise filter', sub: 'Try this if touch misbehaves while charging' }
] as const
type Key = typeof switches[number]['key']

const edges = ['Off', 'USB right', 'USB left']

async function toggle(v: boolean) {
  touch.on = v
  if (!await applyTouch()) touch.on = !v
}
async function set(key: Key | 'edge', v: number) {
  const before = touch[key]
  touch[key] = v
  if (!await applyTouch()) touch[key] = before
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
      <div v-for="s in switches" :key="s.key" class="row">
        <span class="grow"><span class="title">{{ s.name }}</span><span class="sub">{{ s.sub }}</span></span>
        <Switch :model-value="touch[s.key] === 1" :label="s.name" :disabled="!touch.linked || !touch.on" @update:model-value="(v: boolean) => set(s.key, Number(v))" />
      </div>
      <div class="row control">
        <div class="head"><span class="title">Edge rejection</span><span class="sub">For landscape grip. The system may change this on rotation</span></div>
        <div class="buttons">
          <button v-for="(name, i) in edges" :key="name" type="button" class="btn outlined" :class="{ filled: touch.edge === i }"
            :disabled="!touch.linked || !touch.on" :aria-pressed="touch.edge === i" @click="set('edge', i)">{{ name }}</button>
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
.buttons { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.outlined.filled { border-color: var(--md-primary); }
.locked { opacity: .42; filter: grayscale(1); }
.group { transition: opacity .5s, filter .5s; }
</style>
