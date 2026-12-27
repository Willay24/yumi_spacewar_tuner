import { reactive, ref, watch } from 'vue'
import {
  Hct, SchemeTonalSpot, MaterialDynamicColors, argbFromHex, hexFromArgb
} from '@material/material-color-utilities'

export type ColorMode = 'system' | 'light' | 'dark' | 'amoled'

export const palettes = [
  '#1A73E8', '#EA4335', '#34A853', '#9333EA', '#FB8C00', '#009688', '#E91E63', '#FF9CA8',
  '#3F51B5', '#00BCD4', '#FFC107', '#673AB7', '#795548', '#FFEB3B', '#607D8B'
]

const defaults = {
  colorMode: 'system' as ColorMode,
  keyColor: '',            // '' = Monet: follow the manager's colour
  uiScale: 1,
  floatingNav: true,
  swipeNav: true,
  classicBanner: false,
  banner: ''               // data URL of a custom header image
}

function load() {
  try { return { ...defaults, ...JSON.parse(localStorage.getItem('md3e_settings') || '{}') } } catch { return { ...defaults } }
}

export const settings = reactive(load())
export const monetAvailable = ref(false)
export const isDark = ref(true)

const media = window.matchMedia('(prefers-color-scheme: dark)')

const roles = [
  'primary', 'onPrimary', 'primaryContainer', 'onPrimaryContainer',
  'secondary', 'onSecondary', 'secondaryContainer', 'onSecondaryContainer',
  'tertiary', 'tertiaryContainer', 'onTertiaryContainer', 'error', 'errorContainer', 'onErrorContainer',
  'surface', 'onSurface', 'onSurfaceVariant', 'surfaceContainerLow', 'surfaceContainer',
  'surfaceContainerHigh', 'surfaceContainerHighest', 'outline', 'outlineVariant'
] as const

function managerColor() {
  const v = getComputedStyle(document.documentElement).getPropertyValue('--primary').trim()
  return /^#[0-9a-f]{6}/i.test(v) ? v.slice(0, 7) : ''
}

export function scheme(seed: string, dark: boolean, amoled = false): Record<string, string> {
  const s = new SchemeTonalSpot(Hct.fromInt(argbFromHex(seed)), dark, 0)
  const m = new MaterialDynamicColors()
  const out: Record<string, string> = {}
  for (const r of roles) out[r] = hexFromArgb((m as any)[r]().getArgb(s))
  if (amoled) Object.assign(out, {
    surface: '#000000', surfaceContainerLow: '#0a0a0b', surfaceContainer: '#101012',
    surfaceContainerHigh: '#19191c', surfaceContainerHighest: '#222226'
  })
  return out
}

export const seedColor = () => settings.keyColor || managerColor() || '#1A73E8'

export function applyTheme() {
  const dark = settings.colorMode === 'system' ? media.matches : settings.colorMode !== 'light'
  isDark.value = dark
  monetAvailable.value = !!managerColor()
  const root = document.documentElement
  for (const [k, v] of Object.entries(scheme(seedColor(), dark, settings.colorMode === 'amoled'))) {
    root.style.setProperty('--md-' + k.replace(/[A-Z]/g, c => '-' + c.toLowerCase()), v)
  }
  root.style.colorScheme = dark ? 'dark' : 'light'
  // zoom scales the whole layout, like the Android app's density setting
  root.style.setProperty('--ui-scale', String(settings.uiScale))
}

watch(settings, () => {
  applyTheme()
  try { localStorage.setItem('md3e_settings', JSON.stringify(settings)) } catch { /* storage full or unavailable */ }
}, { deep: true })

media.addEventListener('change', applyTheme)
applyTheme()
// The manager's colors.css can arrive after the script
window.addEventListener('load', applyTheme)
