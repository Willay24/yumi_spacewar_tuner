<!-- Header image with the Phone (1) in the middle. Glyph lights follow the Nothing Touch switch -->
<script setup lang="ts">
import { computed } from 'vue'
import { settings } from '@/utils/theme'
import { touch } from '@/utils/touch'
import glyphOff from '@/assets/glyph-off.webp'
import glyphOn from '@/assets/glyph-on.webp'

// Optional: an image saved as src/assets/banner.(jpg|png|webp|gif) is built in as the default
const bundled = Object.values(import.meta.glob('@/assets/banner.{jpg,jpeg,png,webp,gif}', { eager: true, import: 'default' }))[0] as string | undefined
// Lit only when the kernel passed the scan and Nothing Touch is switched on
const lit = computed(() => touch.linked && touch.on)
const image = computed(() => settings.banner || bundled)
</script>

<template>
  <div class="banner">
    <img v-if="image" class="art" :src="image" alt="">
    <template v-else><i class="blob a" /><i class="blob b" /></template>
    <div class="device" :class="{ lit }" role="img" :aria-label="lit ? 'Glyph lights on: Nothing Touch enabled' : 'Glyph lights off'">
      <img :src="glyphOff" alt="">
      <img :src="glyphOn" alt="" class="on">
    </div>
  </div>
</template>

<style scoped>
.banner { position: relative; overflow: hidden; display: grid; place-items: center; min-height: 200px; border-radius: 20px; background: var(--md-secondary-container); }
.art { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.blob { position: absolute; border-radius: 42% 58% 60% 40% / 50% 45% 55% 50%; }
.a { width: 75%; aspect-ratio: 1; top: -18%; left: -16%; background: var(--md-primary-container); }
.b { width: 70%; aspect-ratio: 1; right: -20%; bottom: -16%; background: var(--md-tertiary-container); }
.device { position: relative; width: 82px; height: 170px; filter: drop-shadow(0 6px 14px rgba(0, 0, 0, .55)); }
.device img { position: absolute; inset: 0; width: 100%; height: 100%; }
.device .on { opacity: 0; transition: opacity 1s ease; }
.device.lit .on { opacity: 1; }
</style>
