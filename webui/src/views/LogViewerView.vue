<script setup lang="ts">
import { ref, onMounted, nextTick, computed } from 'vue';
import { Bridge } from '@/utils/bridge';
import { useI18n } from 'vue-i18n';
import AppBar from '@/components/md/AppBar.vue';
import Icon from '@/components/md/Icon.vue';

const { t } = useI18n();
const logContent = ref('');
const loading = ref(false);
const terminalBody = ref<HTMLElement | null>(null);

const fetchLog = async () => {
  loading.value = true;
  try {
    const text = await Bridge.getDaemonLog();
    logContent.value = text || '';
    

    await nextTick();
    if (terminalBody.value) {
      terminalBody.value.scrollTop = terminalBody.value.scrollHeight;
    }
  } finally {
    loading.value = false;
  }
};


const formattedLog = computed(() => {
  if (!logContent.value) return `<div class="log-empty">${t('log_empty')}</div>`;
  
  return logContent.value.split('\n').map(line => {

    if (!line.trim()) return '';


    const safe = line.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    let html = safe.replace(/\[\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}\]/g, match => `<span class="log-time">${match}</span>`);
    

    html = html.replace(/\[INFO\]/g, `<span class="log-info">[INFO]</span>`);
    html = html.replace(/\[WARN\]/g, `<span class="log-warn">[WARN]</span>`);
    html = html.replace(/\[ERROR\]/g, `<span class="log-error">[ERROR]</span>`);
    

    html = html.replace(/\[(yumi[^\]]*|Scheduler|AppDetect|Screen|Boot)\]/g, match => `<span class="log-tag">${match}</span>`);

    return `<div class="log-line">${html}</div>`;
  }).join('');
});

onMounted(() => {
  fetchLog();
});
</script>

<template>
  <AppBar title="Logs">
    <button type="button" class="btn tonal" :disabled="loading" @click="fetchLog"><Icon name="refresh" :size="18" />Refresh</button>
  </AppBar>

  <main class="page">
    <div class="card log">
      <div class="head"><Icon name="terminal" :size="20" /><b>{{ t('view_log') }}</b><span>daemon.log</span></div>
      <div v-if="loading && !logContent" class="empty">{{ t('loading') }}</div>
      <div v-else ref="terminalBody" class="body" tabindex="0"><div v-html="formattedLog" /></div>
    </div>
  </main>
</template>

<style scoped>
.log { display: flex; flex-direction: column; gap: 12px; height: calc(100vh / var(--ui-scale, 1) - 190px - var(--sat) - var(--sab)); min-height: 240px; }
.head { display: flex; align-items: center; gap: 8px; }
.head .md-icon { color: var(--md-primary); }
.head span { margin-left: auto; font-size: 12px; color: var(--md-on-surface-variant); }
.body { flex: 1; overflow: auto; padding: 12px; border-radius: 16px; background: var(--md-surface-container-highest); font: 12px/1.6 ui-monospace, monospace; white-space: pre-wrap; overflow-wrap: anywhere; }
:deep(.log-empty) { color: var(--md-on-surface-variant); }
:deep(.log-line) { margin-bottom: 4px; }
:deep(.log-time) { color: var(--md-on-surface-variant); }
:deep(.log-info) { color: var(--md-primary); font-weight: 700; }
:deep(.log-warn) { color: var(--md-tertiary); font-weight: 700; }
:deep(.log-error) { color: var(--md-error); font-weight: 700; }
:deep(.log-tag) { color: var(--md-secondary); }
</style>
