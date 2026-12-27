<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import Icon from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'

defineOptions({ name: 'ConfigNode' })
const props = defineProps<{
  name: string, value: any, path: string, open: string[],
  isGovernor: (path: string) => boolean, isSteps: (path: string) => boolean
}>()
const emit = defineEmits<{
  toggle: [path: string], edit: [path: string, value: any], change: [path: string, value: boolean], remove: [path: string]
}>()
const { t } = useI18n()

const isObj = () => props.value && typeof props.value === 'object' && !Array.isArray(props.value)
const isProfile = () => props.path.split('/').slice(-2)[0] === 'per_app_profiles'
const label = () => props.isGovernor(props.path) ? t('cpu_governor')
  : props.isSteps(props.path) ? t('freq_range_steps_below') : props.name
function shown() {
  const v = props.value
  if (props.isGovernor(props.path) && v === 'system') return t('governor_system')
  if (!Array.isArray(v)) return String(v)
  if (props.path.endsWith('cluster_profiles')) return `[${v.map((c: any) => c.capacity_weight ?? '?').join(', ')}]`
  return `[${v.join(', ')}]`
}
</script>

<template>
  <div v-if="isObj()" class="node">
    <div class="row">
      <button type="button" class="head" :aria-expanded="open.includes(path)" @click="emit('toggle', path)">
        <span class="grow title">{{ name }}</span>
        <Icon name="expand" :class="{ flip: open.includes(path) }" />
      </button>
      <button v-if="isProfile()" type="button" class="delete" :aria-label="t('delete_rule') + ' ' + name" @click="emit('remove', path)"><Icon name="del" :size="20" /></button>
    </div>
    <div v-if="open.includes(path)" class="group children">
      <ConfigNode v-for="(v, k) in value" :key="k" :name="String(k)" :value="v" :path="`${path}/${k}`" :open="open"
        :is-governor="isGovernor" :is-steps="isSteps"
        @toggle="emit('toggle', $event)" @edit="(p, x) => emit('edit', p, x)" @change="(p, x) => emit('change', p, x)" @remove="emit('remove', $event)" />
    </div>
  </div>

  <div v-else-if="typeof value === 'boolean'" class="row">
    <span class="grow title">{{ label() }}</span>
    <Switch :model-value="value" :label="name" @update:model-value="emit('change', path, $event)" />
  </div>

  <button v-else type="button" class="row" @click="emit('edit', path, value)">
    <span class="grow"><span class="title">{{ label() }}</span><span class="sub">{{ shown() }}</span></span>
    <Icon name="chevron" :size="20" />
  </button>
</template>

<style scoped>
.node { display: flex; flex-direction: column; gap: 2px; }
.row { min-height: 56px; }
.head { flex: 1; display: flex; align-items: center; gap: 12px; text-align: left; min-height: 32px; }
.head .title { font-weight: 700; }
.delete { color: var(--md-error); padding: 6px; }
.flip { transform: rotate(180deg); }
.children { margin: 0 0 6px 12px; }
</style>
