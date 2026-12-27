// src/main.ts
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import '@fontsource-variable/google-sans-flex/wght.css'
import './theme.css'
import './utils/theme'

import App from './App.vue'
import router from './router'
import i18n from './i18n'
import { enableEdgeToEdge } from './kernelsu'

// Draw behind the status and gesture bars instead of leaving grey strips
try { enableEdgeToEdge(true) } catch { /* browser, or a manager without this API */ }

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(i18n)

app.mount('#app')
