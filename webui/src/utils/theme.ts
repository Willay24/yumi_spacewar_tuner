import { ref } from 'vue'

export const themes = [
  { key: 'material', name: 'Material Expressive', desc: 'Black and red, rounded shapes' },
  { key: 'glass', name: 'Liquid Glass', desc: 'Translucent and glossy' },
  { key: 'dark', name: 'Dark', desc: 'Plain and calm' },
  { key: 'light', name: 'Light', desc: 'Clean and bright' },
  { key: 'system', name: 'System default', desc: "Follows your phone's setting" }
]

const media = window.matchMedia('(prefers-color-scheme: dark)')
const read = () => { try { return localStorage.getItem('app_theme') } catch { return null } }
const saved = read()
export const theme = ref(themes.some(t => t.key === saved) ? saved as string : 'material')

export function setTheme(key: string) {
  theme.value = key
  try { localStorage.setItem('app_theme', key) } catch { /* storage unavailable */ }
  document.documentElement.dataset.theme =
    key === 'system' ? (media.matches ? 'dark' : 'light') : key
}

media.addEventListener('change', () => setTheme(theme.value))
setTheme(theme.value)
