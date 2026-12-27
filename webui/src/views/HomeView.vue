<script setup lang="ts">
import { onMounted, computed } from 'vue';
import { useSchedulerStore } from '@/stores/scheduler';
import { useI18n } from 'vue-i18n'; 
import NothingTouch from '@/components/NothingTouch.vue';
import OemFix from '@/components/OemFix.vue';
import { touch } from '@/utils/touch';
import glyphOff from '@/assets/glyph-off.webp';
import glyphOn from '@/assets/glyph-on.webp';

const store = useSchedulerStore();
const { t } = useI18n(); 



const modes = computed(() => [
  { key: 'powersave', name: t('mode_powersave'), desc: t('desc_powersave'), icon: 'shield-o', color: '#4CAF50' },
  { key: 'balance', name: t('mode_balance'), desc: t('desc_balance'), icon: 'balance-o', color: '#2196F3' },
  { key: 'performance', name: t('mode_performance'), desc: t('desc_performance'), icon: 'fire', color: '#FF9800' },
  { key: 'fast', name: t('mode_fast'), desc: t('desc_fast'), icon: 'upgrade', color: '#F44336' },
]);

onMounted(() => {
  store.initData();
});

const handleModeSelect = async (modeKey: string) => {
  await store.switchMode(modeKey);

};


</script>

<template>
  <div class="home-container">

    <header class="device-header">
      <div>
        <h1>Nothing Phone 1</h1>
        <p>Kernel Profile: Spacewar</p>
      </div>
      <div class="device" :class="{ lit: touch.linked }" role="img" :aria-label="touch.linked ? 'Glyph lights on: Nothing Touch detected' : 'Glyph lights off'">
        <img :src="glyphOff" alt="">
        <img :src="glyphOn" alt="" class="on">
      </div>
    </header>

    <div class="header-cards">
      <div class="status-card daemon-card" :class="{ off: !store.isDaemonRunning }">
        <van-icon :name="store.isDaemonRunning ? 'checked' : 'warning-o'" size="32" />
        <div class="info">
          <h2>Spacewar-Tuner</h2>
          <p>{{ store.isDaemonRunning ? t('daemon_running') : t('daemon_stopped') }}</p>
        </div>
      </div>

      <div class="status-card mode-card">
        <van-icon :name="modes.find(m => m.key === store.currentMode)?.icon || 'balance-o'" size="32" />
        <div class="info">
          <h2>{{ modes.find(m => m.key === store.currentMode)?.name || t('unknown_mode') }}</h2>
          <p>{{ t('current_status') }}</p>
        </div>
      </div>
    </div>

    <div class="section-title">{{ t('global_mode') }}</div>
    <van-grid :column-num="2" :gutter="12" :border="false" class="mode-grid">
      <van-grid-item v-for="mode in modes" :key="mode.key">
        <div class="mode-card-content" 
             :class="{ 'is-active': store.currentMode === mode.key }"
             @click="handleModeSelect(mode.key)">
          <van-icon :name="mode.icon" size="26" :color="store.currentMode === mode.key ? '#fff' : 'var(--primary)'" />
          <span class="mode-name">{{ mode.name }}</span>
          <span class="mode-desc">{{ mode.desc }}</span>
        </div>
      </van-grid-item>
    </van-grid>
    
    <NothingTouch />
    <OemFix />
  </div>
</template>

<style scoped>
.home-container {
  padding-bottom: 50px;
    min-height: 100vh;
}




.device-header { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: calc(24px + env(safe-area-inset-top, 0px)) 24px 24px; background: var(--soft); color: var(--on-soft); border-radius: 0 0 32px 32px; }
.device-header h1 { margin: 0; font-size: 22px; line-height: 1.25; }
.device-header p { margin: 10px 0 0; font-size: 13px; color: inherit; opacity: .85; }
.device { position: relative; flex-shrink: 0; width: 77px; height: 160px; }
.device img { position: absolute; inset: 0; width: 100%; height: 100%; }
.device .on { opacity: 0; transition: opacity 1s ease; }
.device.lit .on { opacity: 1; }
.header-cards { display: flex; gap: 12px; margin: 16px; }
.status-card {
  flex: 1; padding: 16px 8px; border-radius: var(--radius); background: var(--card);
  display: flex; flex-direction: column; align-items: center; justify-content: center;
   transition: all 0.3s ease; text-align: center;
}
.status-card .info { margin-top: 8px; }
.status-card h2 { margin: 0; font-size: 14px; font-weight: 600; }
.status-card p { margin: 4px 0 0; opacity: 0.9; font-size: 12px; }


:deep(.van-grid-item__content) { padding: 0 !important; background-color: transparent !important; }


.mode-card-content {
  width: 100%; height: 96px; display: flex; flex-direction: column;
  align-items: center; justify-content: center; background-color: var(--card);
  border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1); box-sizing: border-box;
  cursor: pointer;
}
.mode-card-content:active { transform: scale(0.95); opacity: 0.9; }
.mode-card-content.is-active { background: var(--primary); color: #fff; }
.daemon-card { background: var(--primary); color: #fff; }
.daemon-card.off { background: var(--card); color: var(--dim); }
.mode-name { margin-top: 8px; font-size: 13px; font-weight: 600; }
.mode-desc { margin-top: 4px; font-size: 11px; opacity: .75; }



.section-title {
  margin: 20px 16px 10px; font-size: 13px; color: var(--primary); font-weight: 600;
}
</style>
