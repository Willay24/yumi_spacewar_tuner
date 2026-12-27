<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { exec } from '@/kernelsu'

const on = ref(false)
const ready = ref(false)
const busy = ref(false)
const message = ref('Checking…')
const mock = import.meta.env.DEV || typeof window.ksu === 'undefined'

async function run(action: 'state' | 'on' | 'off') {
  busy.value = true
  try {
    const out = mock
      ? (action === 'off' ? 'off present' : 'on removed')
      : (await exec(`sh /data/adb/modules/yumi/scripts/oem_fix.sh ${action}`) as { stdout: string }).stdout
    const [flag, prop] = out.trim().split(' ')
    ready.value = flag === 'on' || flag === 'off'
    on.value = flag === 'on'
    if (flag === 'unsupported') message.value = 'Needs Android 16 or newer'
    else if (!ready.value) message.value = 'Could not read the status'
    else if (on.value) message.value = prop === 'removed' ? 'OEM unlock property removed' : 'The property is still present'
    else message.value = prop === 'removed' ? 'Off. Reboot to restore the property' : 'Off'
  } catch {
    ready.value = false
    message.value = 'Could not run the script'
  } finally {
    busy.value = false
  }
}

onMounted(() => run('state'))
</script>

<template>
  <div class="section-title">OEM unlock</div>
  <van-cell-group inset :border="false">
    <van-cell title="Hide OEM unlock" :label="message" center>
      <template #right-icon>
        <van-switch :model-value="on" size="24px" :loading="busy" :disabled="!ready"
          @update:model-value="(v: boolean) => run(v ? 'on' : 'off')" />
      </template>
    </van-cell>
  </van-cell-group>
</template>

<style scoped>
.section-title { margin: 24px 16px 10px; font-size: 13px; font-weight: 600; color: var(--primary); }
</style>
