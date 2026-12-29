<script setup lang="ts">
import { onMounted } from 'vue'
import { touch, loadTouch, scanTouch, applyTouch } from '@/utils/touch'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'

const switches = [
  { key: 'glove', name: 'Glove mode', sub: 'Higher sensitivity for gloved fingers' },
  { key: 'charger', name: 'Force charger noise filter', sub: 'The kernel already enables it while charging' }
] as const
const choices = [
  { key: 'edge', name: 'Edge rejection', sub: 'For landscape grip. The system may change this on rotation', extra: false, items: [['Off', 0], ['USB right', 1], ['USB left', 2]] },
  { key: 'deadzone', name: 'Side mistouch guard', sub: 'Ignores touches that start at the left or right edge', extra: true, items: [['Off', 0], ['Low', 15], ['Medium', 30], ['High', 50]] },
  { key: 'slop', name: 'Tap stabiliser', sub: 'Holds small finger wobble. Not used in game mode', extra: true, items: [['Off', 0], ['Low', 6], ['Medium', 12], ['High', 20]] },
  { key: 'retap', name: 'Ghost tap filter', sub: 'Drops an instant second tap on the same spot', extra: true, items: [['Off', 0], ['25 ms', 25], ['40 ms', 40], ['60 ms', 60]] }
] as const
type Key = typeof switches[number]['key'] | typeof choices[number]['key'] | 'game'

async function toggle(v: boolean) {
  touch.on = v
  if (!await applyTouch()) touch.on = !v
}
async function set(key: Key, v: number) {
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
      <div v-if="touch.extras" class="row">
        <span class="grow"><span class="title">Game response</span><span class="sub">Lower latency while dragging. Uses more battery</span></span>
        <Switch :model-value="touch.game === 1" label="Game response" :disabled="!touch.linked || !touch.on" @update:model-value="(v: boolean) => set('game', Number(v))" />
      </div>
      <template v-for="c in choices" :key="c.key">
        <div v-if="!c.extra || touch.extras" class="row control">
          <div class="head"><span class="title">{{ c.name }}</span><span class="sub">{{ c.sub }}</span></div>
          <div class="buttons">
            <button v-for="[label, value] in c.items" :key="value" type="button" class="btn outlined" :class="{ filled: touch[c.key] === value }"
              :disabled="!touch.linked || !touch.on" :aria-pressed="touch[c.key] === value" @click="set(c.key, value)">{{ label }}</button>
          </div>
        </div>
      </template>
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
.buttons { display: grid; grid-auto-flow: column; grid-auto-columns: 1fr; gap: 8px; }
.outlined.filled { border-color: var(--md-primary); }
.locked { opacity: .42; filter: grayscale(1); }
.group { transition: opacity .5s, filter .5s; }
</style>
