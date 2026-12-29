<script setup lang="ts">
import { ref } from 'vue'
import NavBar from '@/components/md/NavBar.vue'
import Welcome from '@/components/Welcome.vue'

// Only the APK has these extras; the manager's WebUI skips the welcome
const inApp = typeof window.ksu?.notificationsGranted === 'function'
const welcome = ref(inApp && !localStorage.getItem('welcomed'))
function done() { localStorage.setItem('welcomed', '1'); welcome.value = false }
</script>

<template>
  <Welcome v-if="welcome" @done="done" />
  <template v-else>
    <router-view v-slot="{ Component, route }">
      <Transition name="page" mode="out-in">
        <div :key="route.path"><component :is="Component" /></div>
      </Transition>
    </router-view>
    <NavBar />
  </template>
</template>
