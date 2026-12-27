<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { Bridge } from '@/utils/bridge';
import { getPackagesInfo } from '@/kernelsu';
import { useSchedulerStore } from '@/stores/scheduler';
import AppBar from '@/components/md/AppBar.vue';
import Icon from '@/components/md/Icon.vue';
import Sheet from '@/components/md/Sheet.vue';

const { t } = useI18n();
const store = useSchedulerStore();


const appLabelMap = ref<Record<string, string>>({});
const apps = ref<string[]>([]);
const searchText = ref('');
const showActionSheet = ref(false);
const selectedPkg = ref('');

const actions = computed(() => [
  ...['powersave', 'balance', 'performance', 'fast', 'fas'].map(modeKey => ({ name: t('mode_' + modeKey), subname: t('desc_' + modeKey), modeKey, isDelete: false })),
  { name: t('delete_rule'), subname: '', modeKey: '', isDelete: true }
]);
const onlyConfigured = ref(false);
const configured = computed(() => apps.value.filter(pkg => store.appRules[pkg]).length);
const noIcon = ref<Record<string, boolean>>({});

const modeLabel = (modeKey: string) => {
  switch (modeKey) {
    case 'powersave': return t('mode_powersave');
    case 'balance': return t('mode_balance');
    case 'performance': return t('mode_performance');
    case 'fast': return t('mode_fast');
    case 'fas': return t('mode_fas');
    default: return modeKey;
  }
};

onMounted(async () => {
  const packages = await Bridge.getInstalledApps();
  apps.value = packages;


  try {
    const infos = getPackagesInfo(packages);
    infos.forEach(info => {
      appLabelMap.value[info.packageName] = info.appLabel;
    });
  } catch (e) {

  }

  await store.initData();
});


const filteredApps = computed(() => {
  const q = searchText.value.toLowerCase();
  return apps.value.filter(pkg =>
    (!onlyConfigured.value || store.appRules[pkg]) &&
    (!q || pkg.toLowerCase().includes(q) || (appLabelMap.value[pkg] || '').toLowerCase().includes(q))
  );
});


const getLabel = (pkg: string) => appLabelMap.value[pkg] || pkg;

const openMenu = (pkg: string) => {
  selectedPkg.value = pkg;
  showActionSheet.value = true;
};

const onSelectAction = async (item: any) => {
  showActionSheet.value = false;
  if (item.isDelete) {
    delete store.appRules[selectedPkg.value];
    await Bridge.saveAppRule(selectedPkg.value, '');
  } else {
    store.appRules[selectedPkg.value] = item.modeKey;
    await Bridge.saveAppRule(selectedPkg.value, item.modeKey);
  }
};
</script>

<template>
  <AppBar title="Apps" />

  <main class="page">
    <div class="card">
      <h2>{{ t('app_management') }}</h2>
      <p>{{ configured }} of {{ apps.length }} apps have their own mode</p>
      <div class="search">
        <Icon name="search" :size="20" />
        <input v-model="searchText" type="search" class="field" :placeholder="t('search_apps')" :aria-label="t('search_apps')">
      </div>
      <div class="chips">
        <button type="button" class="btn" :class="onlyConfigured ? 'outlined' : 'tonal'" :aria-pressed="!onlyConfigured" @click="onlyConfigured = false">All</button>
        <button type="button" class="btn" :class="onlyConfigured ? 'tonal' : 'outlined'" :aria-pressed="onlyConfigured" @click="onlyConfigured = true">Configured</button>
      </div>
    </div>

    <div v-if="filteredApps.length" class="group">
      <button v-for="pkg in filteredApps" :key="pkg" type="button" class="row" @click="openMenu(pkg)">
        <img v-if="!noIcon[pkg]" :src="`ksu://icon/${pkg}`" alt="" loading="lazy" class="app-icon" @error="noIcon[pkg] = true">
        <span v-else class="app-icon letter">{{ getLabel(pkg).split('.').pop()?.[0]?.toUpperCase() }}</span>
        <span class="grow"><span class="title">{{ getLabel(pkg) }}</span><span class="sub">{{ pkg }}</span></span>
        <span v-if="store.appRules[pkg]" class="tag">{{ modeLabel(store.appRules[pkg]) }}</span>
        <Icon v-else name="chevron" :size="20" />
      </button>
    </div>
    <div v-else class="card empty">
      <Icon name="apps" :size="48" />
      <h3>No apps to show</h3>
      <div>{{ onlyConfigured ? 'No app has its own mode yet.' : 'Nothing matches your search.' }}</div>
    </div>

    <Sheet v-model:show="showActionSheet" :title="`${t('select_mode_for')} ${getLabel(selectedPkg)}`">
      <div class="group">
        <button v-for="a in actions" :key="a.name" type="button" class="row" @click="onSelectAction(a)">
          <span class="grow"><span class="title" :class="{ danger: a.isDelete }">{{ a.name }}</span><span class="sub">{{ a.subname }}</span></span>
          <Icon v-if="a.modeKey && store.appRules[selectedPkg] === a.modeKey" name="check" />
        </button>
      </div>
    </Sheet>
  </main>
</template>

<style scoped>
h2 { margin: 0; font-size: 18px; }
p { margin: 6px 0 14px; font-size: 13px; color: var(--md-on-surface-variant); }
.search { position: relative; }
.search .md-icon { position: absolute; left: 16px; top: 14px; color: var(--md-on-surface-variant); }
.search .field { padding-left: 46px; }
.chips { display: flex; gap: 8px; margin-top: 12px; }
.app-icon { width: 40px; height: 40px; flex-shrink: 0; border-radius: 12px; }
.letter { display: grid; place-items: center; font-weight: 700; background: var(--md-secondary-container); }
.danger { color: var(--md-error); }
</style>
