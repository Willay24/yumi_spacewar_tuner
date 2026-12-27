// src/router/index.ts
import { createRouter, createWebHashHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import AppRulesView from '../views/AppRulesView.vue'
import ConfigEditorView from '../views/ConfigEditorView.vue'
import LogViewerView from '../views/LogViewerView.vue'
import SettingsView from '../views/SettingsView.vue'
import type { IconName } from '@/components/md/Icon.vue'

export const tabs: { path: string, label: string, icon: IconName }[] = [
  { path: '/', label: 'Home', icon: 'home' },
  { path: '/apps', label: 'Apps', icon: 'apps' },
  { path: '/config', label: 'Tune', icon: 'tune' },
  { path: '/log', label: 'Logs', icon: 'terminal' },
  { path: '/settings', label: 'Settings', icon: 'palette' }
]

const router = createRouter({
  history: createWebHashHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/apps', name: 'apps', component: AppRulesView },
    { path: '/config', name: 'config', component: ConfigEditorView },
    { path: '/log', name: 'log', component: LogViewerView },
    { path: '/settings', name: 'settings', component: SettingsView }
  ]
})

export default router
