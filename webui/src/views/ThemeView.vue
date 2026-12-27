<script setup lang="ts">
import { themes, theme, setTheme } from '@/utils/theme'
import AboutSection from '@/components/AboutSection.vue'
</script>

<template>
  <van-nav-bar title="Appearance" fixed placeholder />
  <van-radio-group :model-value="theme" @update:model-value="setTheme">
    <van-cell-group inset class="list">
      <van-cell v-for="item in themes" :key="item.key" :title="item.name" :label="item.desc"
        center clickable @click="setTheme(item.key)">
        <template #right-icon><van-radio :name="item.key" /></template>
      </van-cell>
    </van-cell-group>
  </van-radio-group>
  <AboutSection />
</template>

<style scoped>
.list { margin-top: 16px; }
</style>
