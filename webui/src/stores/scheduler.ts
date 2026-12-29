// src/stores/scheduler.ts
import { defineStore } from 'pinia';
import { Bridge } from '@/utils/bridge';

export const useSchedulerStore = defineStore('scheduler', {
  state: () => ({
    currentMode: 'balance',
    appRules: {} as Record<string, string>,
    isDaemonRunning: false,
    loading: false
  }),
  actions: {
    async initData() {
      this.loading = true;
      try {

        const [mode, rules, running] = await Promise.all([
          Bridge.getCurrentMode(),
          Bridge.getAppRules(),
          Bridge.isDaemonRunning() 
        ]);
        this.currentMode = mode;
        this.appRules = rules;
        this.isDaemonRunning = running;
        if (running) window.ksu?.showStatus?.(mode);
      } finally {
        this.loading = false;
      }
    },
    async switchMode(mode: string) {
      await Bridge.setMode(mode);
      this.currentMode = mode;
      window.ksu?.showStatus?.(mode);
    }
  }
});