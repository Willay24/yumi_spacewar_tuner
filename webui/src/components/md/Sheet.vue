<!-- Bottom sheet, or a centred dialog with `dialog` -->
<script setup lang="ts">
defineProps<{ show: boolean, title: string, dialog?: boolean }>()
const emit = defineEmits<{ 'update:show': [value: boolean] }>()
</script>

<template>
  <Teleport to="#app">
    <div v-if="show" class="scrim" :class="{ dialog }" @click.self="emit('update:show', false)" @keydown.esc="emit('update:show', false)">
      <div class="panel" role="dialog" aria-modal="true" :aria-label="title">
        <h2>{{ title }}</h2>
        <slot />
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.scrim { position: fixed; inset: 0; z-index: 50; display: flex; align-items: flex-end; background: rgba(0, 0, 0, .5); }
.panel { width: 100%; max-height: 75vh; overflow-y: auto; padding: 20px 16px calc(20px + var(--sab)); border-radius: 28px 28px 0 0; background: var(--md-surface-container-high); animation: rise .3s var(--spring); }
h2 { margin: 0 8px 16px; font-size: 18px; overflow-wrap: anywhere; }
.dialog { align-items: center; justify-content: center; padding: 24px; }
.dialog .panel { max-width: 360px; padding: 20px 16px; border-radius: 28px; }
.panel :deep(.row) { background: var(--md-surface-container-low); }
@keyframes rise { from { transform: translateY(40px); opacity: 0; } }
</style>
