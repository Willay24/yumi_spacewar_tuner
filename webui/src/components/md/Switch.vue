<script setup lang="ts">
defineProps<{ modelValue: boolean, disabled?: boolean, label: string }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
</script>

<template>
  <button type="button" role="switch" class="switch" :class="{ on: modelValue }" :aria-checked="modelValue" :aria-label="label"
    :disabled="disabled" @click.stop="emit('update:modelValue', !modelValue)"><span /></button>
</template>

<style scoped>
.switch { position: relative; flex-shrink: 0; width: 52px; height: 32px; border-radius: 99px; border: 2px solid var(--md-outline); background: var(--md-surface-container-highest); transition: background .2s; }
span { position: absolute; top: 6px; left: 6px; width: 16px; height: 16px; border-radius: 50%; background: var(--md-outline); transition: all .3s var(--spring); }
.on { background: var(--md-primary); border-color: var(--md-primary); }
.on span { top: 2px; left: 22px; width: 24px; height: 24px; background: var(--md-on-primary); }
.switch:disabled { opacity: .38; }
</style>
