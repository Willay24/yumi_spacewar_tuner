<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { toast } from '@/kernelsu';

const { t } = useI18n();
const copyQQGroup = async () => {
  try {

    await navigator.clipboard.writeText('1036909137');

    toast(t('copied'));
  } catch (err) {

    toast(t('qq_copy_fallback', { qq: '1036909137' }));
  }
};
</script>

<template>
    <div class="section-title">{{ t('about') }}</div>
    <div class="about-card">
      <van-cell-group inset :border="false">
        <van-cell 
          :title="t('qq_group')" 
          value="103609137" 
          icon="qq" 
          clickable 
          @click="copyQQGroup" 
        />
        <van-cell 
          :title="t('tg_group')" 
          :value="t('click_to_join')" 
          icon="chat-o" 
          is-link 
          url="https://t.me/+gp4adLJAsXYzMjc1" 
        />
        <van-cell 
          :title="t('github_repo')" 
          :value="t('click_to_view')" 
          icon="cluster-o" 
          is-link 
          url="https://github.com/Willay24/yumi" 
        />
      </van-cell-group>
    </div>
</template>

<style scoped>
.section-title { margin: 24px 16px 10px; font-size: 14px; font-weight: 600; color: var(--primary); }
</style>
