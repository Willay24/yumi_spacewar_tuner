<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { exec } from '@/kernelsu'

const emit = defineEmits<{ done: [] }>()
const ksu = window.ksu
const step = ref<'intro' | 'check'>('intro')
const busy = ref(false)
const root = ref(false)
const moduleOk = ref(false)
const daemon = ref(false)
const notify = ref(false)

async function check() {
  notify.value = ksu.notificationsGranted()
  if (busy.value || step.value !== 'check') return
  busy.value = true
  try {
    root.value = (await exec('id -u')).stdout.trim() === '0'
    moduleOk.value = root.value && (await exec('test -f /data/adb/modules/yumi/module.prop')).errno === 0
    daemon.value = root.value && (await exec('pidof yumi')).errno === 0
  } finally { busy.value = false }
}

const rows = computed(() => [
  { name: 'Root access', ok: root.value, hint: 'Allow Spacewar Tuner in Magisk, KernelSU or APatch', action: 'Check again', run: check },
  { name: 'Tuner module', ok: moduleOk.value, hint: 'Flash the module zip, then reboot', action: 'Check again', run: check },
  { name: 'Daemon running', ok: daemon.value, hint: 'Reboot after flashing', action: 'Check again', run: check },
  { name: 'Notifications', ok: notify.value, hint: 'Optional: shows the current mode', action: 'Allow', run: () => ksu.requestNotifications() }
])
const ready = computed(() => root.value && moduleOk.value)

function start() { step.value = 'check'; check() }
onMounted(() => addEventListener('app-permissions', check))
onUnmounted(() => removeEventListener('app-permissions', check))
</script>

<template>
  <div class="welcome">
    <Transition name="page" mode="out-in">
      <section v-if="step === 'intro'" key="intro" class="intro">
        <svg class="bolt" viewBox="0 0 24 24" aria-hidden="true"><path pathLength="1" d="M13 2 5 14h6l-1 8 9-13h-6z" /></svg>
        <h1>Spacewar Tuner</h1>
        <p>CPU, touch and Glyph tuning for your Nothing Phone 1.</p>
        <button type="button" class="go" @click="start">Get started</button>
      </section>
      <section v-else key="check">
        <h1>Set up access</h1>
        <ul>
          <li v-for="(r, i) in rows" :key="r.name" :style="{ '--i': i }">
            <span class="dot" :class="{ ok: r.ok }">{{ r.ok ? '✓' : '!' }}</span>
            <div><strong>{{ r.name }}</strong><small v-if="!r.ok">{{ r.hint }}</small></div>
            <button v-if="!r.ok" type="button" :disabled="busy" @click="r.run">{{ r.action }}</button>
          </li>
        </ul>
        <button type="button" class="go" :disabled="!ready" @click="emit('done')">Open tuner</button>
      </section>
    </Transition>
  </div>
</template>

<style scoped>
.welcome { min-height: 100vh; padding: calc(48px + var(--sat)) 24px calc(24px + var(--sab)); display: grid; }
section { display: flex; flex-direction: column; gap: 16px; }
.intro { justify-content: center; align-items: center; text-align: center; }
h1 { margin: 0; font-size: 32px; }
.bolt { width: 112px; height: 112px; fill: var(--md-primary); stroke: var(--md-primary); stroke-width: .6;
  stroke-dasharray: 1; animation: draw 1.4s ease forwards; }
@keyframes draw { from { stroke-dashoffset: 1; fill-opacity: 0; } 60% { fill-opacity: 0; } to { stroke-dashoffset: 0; fill-opacity: 1; } }
ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 8px; }
li { display: flex; align-items: center; gap: 12px; padding: 16px; border-radius: 20px;
  background: var(--md-surface-container-low); animation: rise .4s var(--spring) both; animation-delay: calc(var(--i) * 70ms); }
@keyframes rise { from { opacity: 0; transform: translateY(16px); } }
li div { flex: 1; display: flex; flex-direction: column; }
.dot { width: 28px; height: 28px; border-radius: 50%; display: grid; place-items: center; background: var(--md-surface-container-highest, #8884); transition: background .3s; }
.dot.ok { background: var(--md-primary); color: var(--md-on-primary); }
li button { color: var(--md-primary); font-weight: 600; }
.go { align-self: stretch; margin-top: auto; padding: 16px; border-radius: 28px; background: var(--md-primary); color: var(--md-on-primary); font-weight: 600; }
.intro .go { margin-top: 32px; }
.go:disabled { opacity: .4; }
@media (prefers-reduced-motion: reduce) { .bolt, li { animation: none; } }
</style>
