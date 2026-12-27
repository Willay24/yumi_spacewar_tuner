<script setup lang="ts">
import { onMounted, computed } from 'vue';
import { useSchedulerStore } from '@/stores/scheduler';
import { useI18n } from 'vue-i18n';
import AppBar from '@/components/md/AppBar.vue';
import Icon from '@/components/md/Icon.vue';
import HeaderBanner from '@/components/HeaderBanner.vue';
import NothingTouch from '@/components/NothingTouch.vue';
import GlyphTorch from '@/components/GlyphTorch.vue';
import OemFix from '@/components/OemFix.vue';
import { settings } from '@/utils/theme';
import { touch, scanTouch } from '@/utils/touch';

const store = useSchedulerStore();
const { t } = useI18n();

const modes = computed(() => [
  { key: 'powersave', name: t('mode_powersave'), desc: t('desc_powersave') },
  { key: 'balance', name: t('mode_balance'), desc: t('desc_balance') },
  { key: 'performance', name: t('mode_performance'), desc: t('desc_performance') },
  { key: 'fast', name: t('mode_fast'), desc: t('desc_fast') },
]);
const current = computed(() => modes.value.find(m => m.key === store.currentMode));

onMounted(() => {
  store.initData();
});
</script>

<template>
  <AppBar title="Nothing Phone 1">
    <button type="button" class="btn tonal" :disabled="touch.scanning" @click="scanTouch"><Icon name="radar" :size="18" />Scan node</button>
  </AppBar>

  <main class="page">
    <div class="hero" :class="{ classic: settings.classicBanner }">
      <HeaderBanner />
      <div class="stack">
        <div class="tile daemon" :class="{ off: !store.isDaemonRunning }">
          <Icon :name="store.isDaemonRunning ? 'check_circle' : 'warning'" :size="20" />
          <h2>Spacewar-Tuner</h2>
          <p>{{ store.isDaemonRunning ? t('daemon_running') : t('daemon_stopped') }}</p>
          <Icon class="ghost" name="graphic_eq" :size="64" />
        </div>
        <div class="tile">
          <p class="label">{{ t('current_status') }}</p>
          <h2 class="big">{{ current?.name || t('unknown_mode') }}</h2>
          <p>{{ current?.desc }}</p>
        </div>
      </div>
    </div>

    <section>
      <h2 class="section-title">{{ t('global_mode') }}</h2>
      <div class="modes">
        <button v-for="mode in modes" :key="mode.key" type="button" class="mode" :class="{ active: store.currentMode === mode.key }"
          :aria-pressed="store.currentMode === mode.key" @click="store.switchMode(mode.key)">
          <b>{{ mode.name }}</b>
          <span>{{ mode.desc }}</span>
        </button>
      </div>
    </section>

    <NothingTouch />
    <GlyphTorch />
    <OemFix />
  </main>
</template>

<style scoped>
.hero { display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr); gap: 12px; }
.stack { display: grid; grid-template-rows: 1fr 1fr; gap: 12px; }
.tile { position: relative; overflow: hidden; border-radius: 20px; padding: 14px 16px; background: var(--md-surface-container); }
.tile h2 { margin: 2px 0; font-size: 14px; }
.tile h2.big { font-size: 18px; }
.tile p { margin: 0; font-size: 12px; color: var(--md-on-surface-variant); }
.tile p.label { font-weight: 600; color: var(--md-primary); }
.daemon { background: var(--md-secondary-container); color: var(--md-on-secondary-container); }
.daemon p { color: inherit; }
.daemon.off { background: var(--md-error-container); color: var(--md-on-error-container); }
.ghost { position: absolute; right: -8px; bottom: -10px; opacity: .12; pointer-events: none; }
.classic { grid-template-columns: 1fr; }
.classic .stack { grid-template-rows: none; grid-template-columns: 1fr 1fr; }

.modes { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.mode { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; min-height: 76px; padding: 14px 8px; border-radius: 16px; background: var(--md-surface-container); transition: background .2s, transform .2s; }
.mode b { font-size: 14px; }
.mode span { font-size: 12px; opacity: .75; }
.mode:active { transform: scale(.96); }
.mode.active { background: var(--md-primary); color: var(--md-on-primary); }
</style>
