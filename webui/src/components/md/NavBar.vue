<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from './Icon.vue'
import { tabs } from '@/router'
import { settings } from '@/utils/theme'

const route = useRoute()
const router = useRouter()
const hover = ref('')
let startX = 0

const go = (path: string) => { if (path !== route.path) router.replace(path) }

// Drag across the floating bar to switch tabs
function move(e: PointerEvent) {
  if (!settings.floatingNav || !settings.swipeNav || e.buttons === 0) return
  if (!hover.value && Math.abs(e.clientX - startX) < 12) return
  const nav = e.currentTarget as HTMLElement
  nav.setPointerCapture(e.pointerId)
  const hit = [...nav.querySelectorAll<HTMLElement>('[data-path]')].find(el => {
    const r = el.getBoundingClientRect()
    return e.clientX >= r.left && e.clientX <= r.right
  })
  if (hit) hover.value = hit.dataset.path!
}
function end() {
  if (hover.value) go(hover.value)
  hover.value = ''
}
</script>

<template>
  <nav :class="{ floating: settings.floatingNav }" @pointerdown="startX = $event.clientX" @pointermove="move" @pointerup="end" @pointercancel="hover = ''">
    <button v-for="tab in tabs" :key="tab.path" type="button" :data-path="tab.path" :aria-label="tab.label"
      :aria-current="route.path === tab.path ? 'page' : undefined"
      :class="{ active: (hover || route.path) === tab.path }" @click="go(tab.path)">
      <span class="pill"><Icon :name="tab.icon" /><b>{{ tab.label }}</b></span>
    </button>
  </nav>
</template>

<style scoped>
nav { position: fixed; z-index: 20; left: 0; right: 0; bottom: 0; display: flex; padding: 8px 4px calc(8px + var(--sab)); background: var(--md-surface-container); touch-action: none; }
button { flex: 1; color: var(--md-on-surface-variant); }
.pill { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.pill .md-icon { width: 56px !important; height: 32px !important; padding: 4px 16px; border-radius: 99px; }
b { font-size: 12px; font-weight: 500; }
.active { color: var(--md-on-surface); }
.active .md-icon { background: var(--md-primary-container); color: var(--md-on-primary-container); }

nav.floating { left: 50%; right: auto; bottom: calc(12px + var(--sab)); transform: translateX(-50%); gap: 2px; padding: 6px; border-radius: 99px; box-shadow: 0 4px 20px rgba(0, 0, 0, .3); }
.floating button { flex: none; }
.floating .pill { flex-direction: row; gap: 0; height: 48px; min-width: 44px; justify-content: center; padding: 0 10px; border-radius: 99px; transition: background .3s; }
.floating .md-icon { width: 24px !important; height: 24px !important; padding: 0; background: none !important; }
.floating b { max-width: 0; overflow: hidden; white-space: nowrap; font-weight: 700; transition: max-width .35s var(--spring), margin .35s; }
.floating .active .pill { background: var(--md-primary-container); color: var(--md-on-primary-container); }
.floating .active .md-icon { color: inherit; }
.floating .active b { max-width: 80px; margin-left: 8px; }
</style>
