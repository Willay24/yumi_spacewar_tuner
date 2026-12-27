<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppBar from '@/components/md/AppBar.vue'
import Icon, { type IconName } from '@/components/md/Icon.vue'
import Switch from '@/components/md/Switch.vue'
import Slider from '@/components/md/Slider.vue'
import { settings, palettes, scheme, seedColor, isDark, monetAvailable, type ColorMode } from '@/utils/theme'
import { tabs } from '@/router'
import { toast } from '@/kernelsu'

const { t } = useI18n()

const modes: { key: ColorMode, label: string, icon: IconName }[] = [
  { key: 'system', label: 'System', icon: 'auto' },
  { key: 'light', label: 'Light', icon: 'light' },
  { key: 'dark', label: 'Dark', icon: 'dark' },
  { key: 'amoled', label: 'AMOLED', icon: 'amoled' }
]

const swatches = computed(() => {
  seedColor() // recompute when the selection changes
  return ['', ...palettes].map(color => ({ color, c: scheme(color || (monetAvailable.value ? getPrimary() : '#1A73E8'), isDark.value) }))
})
const getPrimary = () => getComputedStyle(document.documentElement).getPropertyValue('--primary').trim().slice(0, 7)

// Slider works on a copy so the layout does not rescale mid-drag
const scale = ref(Math.round(settings.uiScale * 100))

const picker = ref<HTMLInputElement>()
function setBanner(url: string) {
  const before = settings.banner
  try {
    // check it fits before keeping it
    localStorage.setItem('md3e_banner_test', url)
    localStorage.removeItem('md3e_banner_test')
    settings.banner = url
  } catch {
    settings.banner = before
    toast('That image is too large to save')
  }
}
function pick(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    const url = reader.result as string
    if (file.type === 'image/gif') return setBanner(url)   // keep the animation
    const img = new Image()
    img.onload = () => {
      const k = Math.min(1, 1200 / Math.max(img.width, img.height))
      const canvas = document.createElement('canvas')
      canvas.width = img.width * k
      canvas.height = img.height * k
      canvas.getContext('2d')!.drawImage(img, 0, 0, canvas.width, canvas.height)
      setBanner(canvas.toDataURL('image/webp', .85))
    }
    img.onerror = () => toast('Could not open that image')
    img.src = url
  }
  reader.readAsDataURL(file)
}
const toggleBanner = (on: boolean) => { if (on) picker.value?.click(); else settings.banner = '' }

const links = [
  { label: 'tg_group', url: 'https://t.me/+gp4adLJAsXYzMjc1', icon: 'forum' as IconName },
  { label: 'github_repo', url: 'https://github.com/Willay24/yumi', icon: 'code' as IconName }
]
const copyQQGroup = async () => {
  try {
    await navigator.clipboard.writeText('1036909137')
    toast(t('copied'))
  } catch {
    toast(t('qq_copy_fallback', { qq: '1036909137' }))
  }
}
</script>

<template>
  <AppBar title="Settings" />

  <main class="page">
    <div class="preview" aria-hidden="true">
      <div class="p-bar">Nothing Phone 1</div>
      <div class="p-body">
        <div class="p-hero" :class="{ classic: settings.classicBanner }"><i class="p-banner"><i /></i><i /><i /></div>
        <i class="p-card" />
      </div>
      <div class="p-nav" :class="{ floating: settings.floatingNav }"><i v-for="(tab, i) in tabs" :key="tab.path" :class="{ on: i === 0 }"><Icon :name="tab.icon" :size="11" /></i></div>
    </div>

    <section>
      <h2 class="section-title">Color Palette</h2>
      <div class="swatches">
        <button v-for="s in swatches" :key="s.color" type="button" class="swatch" :class="{ on: settings.keyColor === s.color }"
          :style="{ background: s.c.surfaceContainer }" :aria-pressed="settings.keyColor === s.color"
          :aria-label="s.color ? 'Palette ' + s.color : 'Monet: follow system colour'" @click="settings.keyColor = s.color">
          <span :style="{ background: `linear-gradient(${s.c.primaryContainer} 50%, ${s.c.tertiaryContainer} 50%)` }">
            <b :style="{ background: s.c.primary, color: s.c.onPrimary }"><Icon v-if="settings.keyColor === s.color" name="check" :size="16" /></b>
          </span>
        </button>
      </div>
      <p class="note">{{ settings.keyColor ? 'Custom palette' : monetAvailable ? 'Monet: following your manager theme' : 'Monet is not available here, using blue' }}</p>
    </section>

    <section>
      <h2 class="section-title">Theme Mode</h2>
      <div class="card modes">
        <button v-for="m in modes" :key="m.key" type="button" :class="{ on: settings.colorMode === m.key }" :aria-pressed="settings.colorMode === m.key"
          :aria-label="m.label" @click="settings.colorMode = m.key"><Icon :name="m.icon" /><span>{{ m.label }}</span></button>
      </div>
    </section>

    <section>
      <h2 class="section-title">Layout &amp; Navigation</h2>
      <div class="group">
        <div class="row">
          <Icon name="image" />
          <span class="grow"><span class="title">Custom Header Image</span><span class="sub">{{ settings.banner ? 'Custom image or GIF active' : 'Default header' }}</span></span>
          <Switch :model-value="!!settings.banner" label="Custom Header Image" @update:model-value="toggleBanner" />
        </div>
        <button v-if="settings.banner" type="button" class="row" @click="picker?.click()">
          <Icon name="image" /><span class="grow"><span class="title">Select Image or GIF</span><span class="sub">Cropped to fit the header</span></span>
        </button>
        <div class="row">
          <Icon name="banner" />
          <span class="grow"><span class="title">Classic Banner Layout</span><span class="sub">{{ settings.classicBanner ? 'Full-width header above status cards' : 'Split header beside status cards' }}</span></span>
          <Switch v-model="settings.classicBanner" label="Classic Banner Layout" />
        </div>
        <div class="row">
          <Icon name="carousel" />
          <span class="grow"><span class="title">Floating Navigation Bar</span><span class="sub">Show compact bottom bar</span></span>
          <Switch v-model="settings.floatingNav" label="Floating Navigation Bar" />
        </div>
        <div v-if="settings.floatingNav" class="row">
          <Icon name="swipe" />
          <span class="grow"><span class="title">Swipe to Switch Tabs</span><span class="sub">Drag across the floating bar</span></span>
          <Switch v-model="settings.swipeNav" label="Swipe to Switch Tabs" />
        </div>
      </div>
      <input ref="picker" type="file" accept="image/*" hidden @change="pick">
    </section>

    <section>
      <h2 class="section-title">Interface Scale</h2>
      <div class="group">
        <div class="row">
          <Icon name="format_size" />
          <div class="grow">
            <span class="title">UI Scale</span><span class="sub">{{ scale }}%</span>
            <Slider v-model="scale" :min="75" :max="125" :step="5" label="UI Scale" @change="settings.uiScale = $event / 100" />
          </div>
        </div>
      </div>
    </section>

    <section>
      <h2 class="section-title">{{ t('about') }}</h2>
      <div class="group">
        <button type="button" class="row" @click="copyQQGroup">
          <Icon name="forum" /><span class="grow"><span class="title">{{ t('qq_group') }}</span><span class="sub">103609137</span></span>
        </button>
        <a v-for="l in links" :key="l.url" class="row" :href="l.url">
          <Icon :name="l.icon" /><span class="grow title">{{ t(l.label) }}</span><Icon name="link" :size="18" />
        </a>
      </div>
    </section>
  </main>
</template>

<style scoped>
a.row { color: inherit; text-decoration: none; }
.preview { align-self: center; width: 46%; aspect-ratio: 9 / 18; display: flex; flex-direction: column; overflow: hidden; border: 2px solid var(--md-outline-variant); border-radius: 24px; box-shadow: 0 6px 20px rgba(0, 0, 0, .25); }
.preview i { display: block; font-style: normal; border-radius: 10px; background: var(--md-surface-container-highest); }
.p-bar { padding: 14px 12px 10px; font-weight: 700; font-size: 12px; background: var(--md-surface-container); }
.p-body { flex: 1; display: flex; flex-direction: column; gap: 8px; padding: 10px; }
.p-hero { display: grid; grid-template: 1fr 1fr / 1.3fr 1fr; gap: 6px; height: 72px; }
.p-hero .p-banner { grid-row: span 2; display: grid; place-items: center; background: var(--md-secondary-container); }
.p-banner i { width: 16px; height: 32px; border-radius: 4px; background: var(--md-on-secondary-container) !important; }
.p-hero.classic { grid-template: 44px 22px / 1fr 1fr; height: auto; }
.p-hero.classic .p-banner { grid-area: 1 / 1 / 2 / 3; }
.p-card { height: 44px; }
.p-nav { display: flex; justify-content: space-around; padding: 8px 4px; background: var(--md-surface-container); }
.p-nav.floating { margin: 0 10px 10px; border-radius: 99px; padding: 6px 4px; }
.p-nav i { display: grid; place-items: center; width: 20px; height: 18px; background: none; }
.p-nav i.on { background: var(--md-primary-container); }

.swatches { display: flex; gap: 12px; overflow-x: auto; scrollbar-width: none; }
.swatch { flex-shrink: 0; display: grid; place-items: center; width: 72px; height: 72px; border-radius: 20px; }
.swatch > span { display: grid; place-items: center; width: 48px; height: 48px; border-radius: 16px; transition: border-radius .3s var(--spring); }
.swatch b { display: grid; place-items: center; width: 22px; height: 22px; border-radius: 50%; }
.swatch.on > span { border-radius: 24px; outline: 2px solid var(--md-primary); outline-offset: 4px; }
.note { margin: 8px 16px 0; font-size: 12px; color: var(--md-on-surface-variant); }

.modes { display: flex; gap: 2px; padding: 12px; }
.modes button { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 10px 0; font-size: 11px; border-radius: 8px; background: var(--md-surface-container-highest); transition: border-radius .3s var(--spring); }
.modes button:first-child { border-radius: 99px 8px 8px 99px; }
.modes button:last-child { border-radius: 8px 99px 99px 8px; }
.modes button.on { border-radius: 99px; background: var(--md-primary); color: var(--md-on-primary); }
</style>
