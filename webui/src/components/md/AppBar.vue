<script setup lang="ts">
defineProps<{ title: string }>()
</script>

<template>
  <header class="app-bar">
    <h1>{{ title }}</h1>
    <slot />
  </header>
</template>

<style scoped>
.app-bar { position: sticky; top: 0; z-index: 10; display: flex; align-items: center; justify-content: space-between; gap: 12px; min-height: calc(72px + var(--sat)); padding: calc(12px + var(--sat)) 16px 8px; background: var(--md-surface); }
h1 { margin: 0; font-size: 22px; font-weight: 700; line-height: 1.25; }
</style>
