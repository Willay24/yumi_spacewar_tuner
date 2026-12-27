<template>
  <van-config-provider>
    <router-view />
    <van-tabbar route safe-area-inset-bottom>
      <van-tabbar-item to="/" icon="shield-o">Home</van-tabbar-item>
      <van-tabbar-item to="/apps" icon="apps-o">Apps</van-tabbar-item>
      <van-tabbar-item to="/config" icon="setting-o">Tune</van-tabbar-item>
      <van-tabbar-item to="/log" icon="notes-o">Logs</van-tabbar-item>
      <van-tabbar-item to="/theme" icon="brush-o">Theme</van-tabbar-item>
    </van-tabbar>
  </van-config-provider>
</template>
