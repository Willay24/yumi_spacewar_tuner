<script setup lang="ts">
import { onMounted, computed } from 'vue';
import { useSchedulerStore } from '@/stores/scheduler';
import { useI18n } from 'vue-i18n'; 
import { toast } from '@/kernelsu';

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


const copyQQGroup = async () => {
  try {

    await navigator.clipboard.writeText('1036909137');

    toast(t('copied'));
  } catch (err) {

    toast(t('qq_copy_fallback', { qq: '1036909137' }));
  }
};
</script>

<template>
  <div class="home-container">

    <div class="welcome-card">
      <div class="welcome-content">
        <h2>{{ t('welcome') }}</h2>
        <van-icon name="smile-o" size="36"/>
      </div>
    </div>
    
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
    
    <div class="section-title">{{ t('about') }}</div>
    <div class="about-card">
      <van-cell-group inset :border="false">
        <van-cell 
          :title="t('qq_group')" 
          value="103609137" 
          icon="qq" 
          clickable 
          @click="copyQQGroup" 
        />
        <van-cell 
          :title="t('tg_group')" 
          :value="t('click_to_join')" 
          icon="chat-o" 
          is-link 
          url="https://t.me/+gp4adLJAsXYzMjc1" 
        />
        <van-cell 
          :title="t('github_repo')" 
          :value="t('click_to_view')" 
          icon="cluster-o" 
          is-link 
          url="https://github.com/Willay24/yumi" 
        />
      </van-cell-group>
    </div>

    <div class="section-title">{{ t('more_features') }}</div>
    <div class="grid-menu">
        <van-grid clickable :column-num="3" :gutter="12" :border="false">
            <van-grid-item icon="apps-o" :text="t('app_management')" to="/apps" />
            <van-grid-item icon="setting-o" :text="t('detailed_config')" to="/config" />
            <van-grid-item icon="notes-o" :text="t('view_log')" to="/log" />
        </van-grid>
    </div>
  </div>
</template>

<style scoped>
.home-container {
  padding-bottom: 50px;
    min-height: 100vh;
}




.welcome-card {
  margin: 16px 16px 4px; padding: 24px 20px; border-radius: 16px;
  background: var(--soft); color: var(--on-soft);
}
.welcome-content { display: flex; justify-content: space-between; align-items: center; }
.welcome-content h2 { margin: 0; font-size: 20px; font-weight: 600; letter-spacing: 0.5px; }


.header-cards { display: flex; gap: 12px; margin: 16px; }
.status-card {
  flex: 1; padding: 16px 8px; border-radius: var(--radius); background: var(--card);
  display: flex; flex-direction: column; align-items: center; justify-content: center;
   transition: all 0.3s ease; text-align: center;
}
.status-card .info { margin-top: 8px; }
.status-card h2 { margin: 0; font-size: 16px; font-weight: 600; }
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
.mode-name { margin-top: 8px; font-size: 14px; font-weight: 600; }
.mode-desc { margin-top: 4px; font-size: 11px; opacity: .75; }


.about-card :deep(.van-cell-group--inset) {
  margin: 0 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.section-title {
  margin: 20px 16px 10px; font-size: 14px; color: var(--primary); font-weight: 600;
}
</style>
