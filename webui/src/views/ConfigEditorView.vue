<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { Bridge } from '@/utils/bridge';

import AppBar from '@/components/md/AppBar.vue';
import Icon from '@/components/md/Icon.vue';
import Sheet from '@/components/md/Sheet.vue';
import ConfigNode from '@/components/ConfigNode.vue';

import { toast } from '@/kernelsu';

const { t } = useI18n();
const activeTab = ref('rules');
const currentData = ref<any>({});
const loading = ref(false);
const activeNames = ref<string[]>([]);

const showEditDialog = ref(false);
const editingKeyPath = ref('');
const editingValue = ref('');
const editingType = ref<'string' | 'number' | 'array'>('string');

const modeOption = (modeKey: string) => ({ name: t('mode_' + modeKey), subname: t('desc_' + modeKey), modeKey });
const modeActions = computed(() => ['powersave', 'balance', 'performance', 'fast'].map(modeOption));
const appModeActions = computed(() => [
  ...['powersave', 'balance', 'performance', 'fast', 'fas'].map(modeOption),
  { name: t('delete_rule'), subname: '', modeKey: '', isDelete: true }
]);
const loglevelActions = computed(() => [
  { name: t('loglevel_off'), level: 'OFF' },
  { name: t('loglevel_error'), level: 'ERROR' },
  { name: t('loglevel_warn'), level: 'WARN' },
  { name: t('loglevel_info'), level: 'INFO' },
  { name: t('loglevel_debug'), level: 'DEBUG' },
  { name: t('loglevel_trace'), level: 'TRACE' }
]);

const showModeSheet = ref(false);
const showAppModeSheet = ref(false);
const showLoglevelSheet = ref(false);
const showGovernorSheet = ref(false);
const governorLoading = ref(false);
const governorNames = ref<string[]>([]);
const governorActions = computed(() => [
  { name: t('governor_system'), governor: 'system' },
  ...governorNames.value.map(governor => ({ name: governor, governor }))
]);

const isObj = (v: any) => v && typeof v === 'object' && !Array.isArray(v);
const isGovernorPath = (path: string) => path === 'fas_rules/governor'
  || /^(powersave|balance|performance|fast)\/(cpu_load_governor|CpuLoadGovernor)\/governor$/.test(path);

const isFrequencyStepsPath = (path: string) => path.endsWith('/freq_range_steps_below');
const isFrequencySteps = (value: unknown): value is number =>
  typeof value === 'number' && Number.isInteger(value) && value >= 0 && value <= 0xffffffff;
const editingFrequencySteps = computed(() => isFrequencyStepsPath(editingKeyPath.value));
const validFrequencySteps = computed(() => /^\d+$/.test(editingValue.value)
  && isFrequencySteps(Number(editingValue.value)));

const withFrequencySettings = (config: any, defaultSteps: number, defaultGovernor = 'system') => ({
  ...config,
  governor: config?.governor === undefined
    ? defaultGovernor
    : typeof config.governor === 'string' ? config.governor.trim() || 'system' : 'system',
  freq_range_steps_below: isFrequencySteps(config?.freq_range_steps_below)
    ? config.freq_range_steps_below
    : defaultSteps
});

const displayedData = computed(() => {
  const data = { ...currentData.value };
  if (activeTab.value === 'rules') {
    data.fas_rules = withFrequencySettings(data.fas_rules, 1, 'schedutil');
  } else {
    for (const mode of modeActions.value) {
      const config = data[mode.modeKey];
      const key = config?.CpuLoadGovernor && !config.cpu_load_governor ? 'CpuLoadGovernor' : 'cpu_load_governor';
      data[mode.modeKey] = { ...config, [key]: withFrequencySettings(config?.[key], 2) };
    }
  }
  return data;
});

const openGovernorSheet = async () => {
  showGovernorSheet.value = true;
  governorLoading.value = true;
  governorNames.value = [];
  try {
    const policies = await Bridge.getCpuPolicies();
    const [first = [], ...otherPolicies] = await Promise.all(
      policies.map(policy => Bridge.getAvailableGovernors(policy))
    );
    governorNames.value = [...new Set(first)]
      .filter(name => name !== 'system' && /^[a-zA-Z0-9_-]+$/.test(name)
        && otherPolicies.every(names => names.includes(name)))
      .sort();
  } finally {
    governorLoading.value = false;
  }
};

const collectExpandPaths = (obj: any, basePath: string): string[] => {
  const result: string[] = [];
  if (!isObj(obj)) return result;
  Object.entries(obj).forEach(([key, val]) => {
    if (isObj(val)) {
      const p = basePath ? `${basePath}/${key}` : key;
      const depth = p.split('/').length - 1;
      if (depth < 2) {
        result.push(p);
        result.push(...collectExpandPaths(val, p));
      }
    }
  });
  return result;
};

const loadData = async () => {
  loading.value = true;
  try {
    currentData.value = activeTab.value === 'rules'
      ? await Bridge.getRulesConfig()
      : await Bridge.getMainConfig();
    activeNames.value = collectExpandPaths(displayedData.value, '');
  } catch (e) {

    toast(t('load_failed'));
  } finally {
    loading.value = false;
  }
};

onMounted(loadData);

const saveConfig = async () => {
  try {
    if (activeTab.value === 'rules') await Bridge.saveRulesConfig(currentData.value);
    else await Bridge.saveMainConfig(currentData.value);

    toast(t('saved'));
  } catch (e) {

    toast(t('save_failed'));
  }
};

const setDeepValue = (obj: any, path: string, value: any) => {
  const keys = path.split('/');
  let current = obj;
  for (let i = 0; i < keys.length - 1; i++) {
    const k = keys[i] as string;
    if (!current[k]) current[k] = {};
    current = current[k];
  }
  current[keys[keys.length - 1] as string] = value;
};

const handleItemClick = (fullPath: string, value: any) => {
  if (typeof value === 'boolean') return;

  editingKeyPath.value = fullPath;

  if (fullPath === 'global_mode') { showModeSheet.value = true; return; }
  if (fullPath.startsWith('app_modes/')) { showAppModeSheet.value = true; return; }
  if (fullPath === 'meta/language') { return; }
  if (fullPath === 'meta/loglevel') { showLoglevelSheet.value = true; return; }
  if (isGovernorPath(fullPath)) { void openGovernorSheet(); return; }

  const isArrayField = Array.isArray(value) || fullPath === 'ignored_apps' || fullPath.endsWith('fps_gears') || fullPath.endsWith('target_fps') || fullPath.endsWith('cluster_profiles');

  if (isArrayField) { 
    editingType.value = 'array'; 
    if (fullPath.endsWith('cluster_profiles') && Array.isArray(value)) {
      editingValue.value = value.map((v: any) => v.capacity_weight ?? 1.0).join(', ');
    } else {
      editingValue.value = Array.isArray(value) ? value.join(', ') : ''; 
    }
  }
  else if (typeof value === 'number') { 
    editingType.value = 'number'; 
    editingValue.value = String(value); 
  }
  else { 
    editingType.value = 'string'; 
    editingValue.value = String(value); 
  }
  showEditDialog.value = true;
};

const confirmEdit = () => {
  if (editingFrequencySteps.value && !validFrequencySteps.value) return;
  let val: any = editingValue.value;
  if (editingType.value === 'number') val = Number(val);
  
  if (editingType.value === 'array') {
    const strArray = val.split(',').map((s: string) => s.trim()).filter((s: string) => s !== '');
    
    if (editingKeyPath.value.includes('fps')) {
      val = strArray.map(Number).filter((n: number) => !isNaN(n));
    } else if (editingKeyPath.value.endsWith('cluster_profiles')) {
      val = strArray.map(Number).filter((n: number) => !isNaN(n)).map((n: number) => ({ capacity_weight: n }));
    } else {
      val = strArray;
    }
  }
  setDeepValue(currentData.value, editingKeyPath.value, val);
  saveConfig();
  showEditDialog.value = false;
};

const onSelectMode = (a: any) => { currentData.value.global_mode = a.modeKey; saveConfig(); showModeSheet.value = false; };
const onSelectAppMode = (a: any) => {
  const pkg = editingKeyPath.value.split('/').pop() || '';
  if (a.isDelete) delete currentData.value.app_modes[pkg];
  else currentData.value.app_modes[pkg] = a.modeKey;
  saveConfig(); showAppModeSheet.value = false;
};
const onSelectLoglevel = (a: any) => { setDeepValue(currentData.value, 'meta/loglevel', a.level); saveConfig(); showLoglevelSheet.value = false; };
const onSelectGovernor = (action: { governor: string }) => {
  setDeepValue(currentData.value, editingKeyPath.value, action.governor);
  showGovernorSheet.value = false;
  saveConfig();
};

const toggleValue = (path: string, value: boolean) => { setDeepValue(currentData.value, path, value); saveConfig(); };

const deletePath = ref('');
const deleteName = computed(() => deletePath.value.split('/').pop() || '');
const confirmDelete = () => {
  const keys = deletePath.value.split('/');
  const target = keys.pop() as string;
  let obj = currentData.value;
  for (const k of keys) obj = obj[k];
  delete obj[target];
  deletePath.value = '';
  saveConfig();
};

const toggleOpen = (path: string) => {
  activeNames.value = activeNames.value.includes(path)
    ? activeNames.value.filter(p => p !== path)
    : [...activeNames.value, path];
};

const switchTab = (tab: string) => {
  if (activeTab.value === tab) return;
  activeTab.value = tab;
  currentData.value = {};
  loadData();
};

const sheet = computed(() => {
  if (showModeSheet.value) return { title: 'global_mode', options: modeActions.value, pick: onSelectMode };
  if (showAppModeSheet.value) return { title: editingKeyPath.value.split('/').pop() || '', options: appModeActions.value, pick: onSelectAppMode };
  if (showLoglevelSheet.value) return { title: 'loglevel', options: loglevelActions.value, pick: onSelectLoglevel };
  if (showGovernorSheet.value) return { title: t('cpu_governor'), options: governorActions.value.map(a => ({ ...a, subname: '' })), pick: onSelectGovernor };
  return null;
});
const closeSheet = () => {
  showModeSheet.value = showAppModeSheet.value = showLoglevelSheet.value = showGovernorSheet.value = false;
};
</script>

<template>
  <AppBar title="Tune">
    <button type="button" class="btn tonal" :aria-label="'Reload'" @click="loadData"><Icon name="refresh" :size="18" />Reload</button>
  </AppBar>

  <main class="page">
    <div class="segmented">
      <button v-for="tab in ['rules', 'config']" :key="tab" type="button" :class="{ active: activeTab === tab }"
        :aria-pressed="activeTab === tab" @click="switchTab(tab)">{{ t(tab + '_tab') }}</button>
    </div>

    <div v-if="loading" class="card empty">{{ t('loading') }}</div>
    <div v-else class="group tree">
      <ConfigNode v-for="(val, key) in displayedData" :key="key" :name="String(key)" :value="val" :path="String(key)"
        :open="activeNames" :is-governor="isGovernorPath" :is-steps="isFrequencyStepsPath"
        @toggle="toggleOpen" @edit="handleItemClick" @change="toggleValue" @remove="deletePath = $event" />
    </div>

    <Sheet dialog :show="showEditDialog" :title="editingFrequencySteps ? t('freq_range_steps_below') : t('edit')" @update:show="showEditDialog = $event">
      <form @submit.prevent="confirmEdit">
        <p class="hint">{{ editingFrequencySteps ? t('freq_range_steps_hint') : editingKeyPath.replace(/\//g, ' > ') }}</p>
        <input v-model="editingValue" class="field" :inputmode="editingType === 'number' ? 'decimal' : 'text'" :aria-label="t('edit')">
        <p v-if="editingFrequencySteps && !validFrequencySteps" class="hint error">{{ t('freq_range_steps_invalid') }}</p>
        <div class="actions">
          <button type="button" class="btn text" @click="showEditDialog = false">{{ t('cancel') }}</button>
          <button type="submit" class="btn filled" :disabled="editingFrequencySteps && !validFrequencySteps">OK</button>
        </div>
      </form>
    </Sheet>

    <Sheet dialog :show="!!deletePath" :title="t('confirm_delete_title')" @update:show="deletePath = ''">
      <p class="hint">{{ t('confirm_delete_message', { name: deleteName }) }}</p>
      <div class="actions">
        <button type="button" class="btn text" @click="deletePath = ''">{{ t('cancel') }}</button>
        <button type="button" class="btn filled" @click="confirmDelete">{{ t('delete_rule') }}</button>
      </div>
    </Sheet>

    <Sheet :show="!!sheet" :title="sheet?.title || ''" @update:show="closeSheet">
      <p v-if="showGovernorSheet && governorLoading" class="hint">{{ t('loading') }}</p>
      <div class="group">
        <button v-for="a in sheet?.options" :key="a.name" type="button" class="row" @click="sheet?.pick(a as any)">
          <span class="grow"><span class="title">{{ a.name }}</span><span v-if="(a as any).subname" class="sub">{{ (a as any).subname }}</span></span>
        </button>
      </div>
    </Sheet>
  </main>
</template>

<style scoped>
.segmented { display: flex; gap: 8px; }
.segmented button { flex: 1; min-height: 44px; font-weight: 600; background: var(--md-surface-container); border-radius: 99px; transition: background .2s, color .2s; }
.segmented button.active { background: var(--md-primary); color: var(--md-on-primary); }
/* Every box in the tree has the same shape and height, whatever its position */
.tree, .tree :deep(.group), .tree :deep(.node) { gap: 6px; }
.page .tree :deep(.row.row) { min-height: 64px; border-radius: 16px; }
.hint { margin: 0 8px 12px; font-size: 12px; color: var(--md-on-surface-variant); overflow-wrap: anywhere; }
.error { margin-top: 8px; color: var(--md-error); }
.actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 16px; }
</style>
