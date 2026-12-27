<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { exec } from '@/kernelsu'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'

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
  <section>
    <h2 class="section-title">OEM unlock</h2>
    <div class="group">
      <div class="row">
        <Icon name="lock" />
        <span class="grow"><span class="title">Hide OEM unlock</span><span class="sub">{{ message }}</span></span>
        <Switch :model-value="on" label="Hide OEM unlock" :disabled="!ready || busy" @update:model-value="(v: boolean) => run(v ? 'on' : 'off')" />
      </div>
    </div>
  </section>
</template>
