<script setup lang="ts">
import { onMounted } from 'vue'
import { touch, loadTouch, scanTouch, applyTouch } from '@/utils/touch'

const sliders = [
  { key: 'sens', name: 'Sensitivity', max: 4 },
  { key: 'tol', name: 'Touch tolerance', max: 4 },
  { key: 'edge', name: 'Edge filter', max: 3 }
] as const

onMounted(loadTouch)
</script>

<template>
  <div class="section-title">Nothing Touch</div>
  <van-cell-group inset :border="false">
    <van-cell title="Kernel support" :label="touch.message" center>
      <template #value>
        <van-button size="small" round type="primary" :loading="touch.scanning" @click="scanTouch">Scan</van-button>
      </template>
    </van-cell>
  </van-cell-group>
  <van-cell-group inset :border="false" class="controls" :class="{ locked: !touch.linked }" :inert="!touch.linked">
    <van-cell title="Enable Nothing Touch" center>
      <template #right-icon>
        <van-switch v-model="touch.on" size="24px" :disabled="!touch.linked" @change="applyTouch" />
      </template>
    </van-cell>
    <van-cell v-for="s in sliders" :key="s.key" :title="s.name" :value="touch[s.key]">
      <template #label>
        <van-slider v-model="touch[s.key]" class="slider" :min="0" :max="s.max" :disabled="!touch.linked || !touch.on" @change="applyTouch" />
      </template>
    </van-cell>
  </van-cell-group>
</template>

<style scoped>
.section-title { margin: 24px 16px 10px; font-size: 14px; font-weight: 600; color: var(--primary); }
.controls { margin-top: 12px; transition: opacity .5s, filter .5s; }
.locked { opacity: .38; filter: grayscale(1); }
.slider { margin: 14px 12px 8px; }
</style>
