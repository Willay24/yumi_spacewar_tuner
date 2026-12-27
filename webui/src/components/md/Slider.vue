<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{ modelValue: number, min?: number, max: number, step?: number, disabled?: boolean, label: string }>(), { min: 0, step: 1 })
const emit = defineEmits<{ 'update:modelValue': [value: number], change: [value: number] }>()

const pct = computed(() => ((props.modelValue - props.min) / (props.max - props.min)) * 100)
const stops = computed(() => {
  const n = Math.round((props.max - props.min) / props.step)
  return n <= 20 ? n + 1 : 0
})
const value = (e: Event) => Number((e.target as HTMLInputElement).value)
</script>

<template>
  <div class="slider" :class="{ disabled }" :style="{ '--p': pct / 100 }">
    <div class="track active" />
    <div class="track rest" />
    <div class="stops"><i v-for="i in stops" :key="i" /></div>
    <div class="handle" />
    <input type="range" :min="min" :max="max" :step="step" :value="modelValue" :disabled="disabled" :aria-label="label"
      @input="emit('update:modelValue', value($event))" @change="emit('change', value($event))">
  </div>
</template>

<style scoped>
.slider { position: relative; height: 44px; --x: calc(var(--p) * (100% - 4px)); }
.track { position: absolute; top: 14px; height: 16px; }
.active { left: 0; width: max(0px, calc(var(--x) - 6px)); border-radius: 8px 2px 2px 8px; background: var(--md-primary); }
.rest { left: calc(var(--x) + 10px); right: 0; border-radius: 2px 8px 8px 2px; background: var(--md-secondary-container); }
.stops { position: absolute; inset: 20px 4px auto; display: flex; justify-content: space-between; }
.stops i { width: 4px; height: 4px; border-radius: 50%; background: var(--md-on-surface-variant); opacity: .6; }
.handle { position: absolute; top: 0; left: var(--x); width: 4px; height: 44px; border-radius: 4px; background: var(--md-primary); }
input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; touch-action: pan-y; }
input:focus-visible ~ .handle, .slider:focus-within .handle { box-shadow: 0 0 0 3px var(--md-primary-container); }
.disabled { opacity: .38; }
</style>
