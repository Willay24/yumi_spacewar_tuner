// src/router/index.ts
import { createRouter, createWebHashHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import AppRulesView from '../views/AppRulesView.vue'
import ConfigEditorView from '../views/ConfigEditorView.vue'
import LogViewerView from '../views/LogViewerView.vue'
import ThemeView from '../views/ThemeView.vue'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/apps', name: 'apps', component: AppRulesView },
    { path: '/config', name: 'config', component: ConfigEditorView },
    { path: '/log', name: 'log', component: LogViewerView },
    { path: '/theme', name: 'theme', component: ThemeView }
  ]
})

export default router