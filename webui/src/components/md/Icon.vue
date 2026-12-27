<script lang="ts">
import graphic_eq from '@material-symbols/svg-600/rounded/graphic_eq-fill.svg?raw'
import home from '@material-symbols/svg-600/rounded/home-fill.svg?raw'
import apps from '@material-symbols/svg-600/rounded/apps-fill.svg?raw'
import tune from '@material-symbols/svg-600/rounded/tune-fill.svg?raw'
import terminal from '@material-symbols/svg-600/rounded/terminal-fill.svg?raw'
import palette from '@material-symbols/svg-600/rounded/palette-fill.svg?raw'
import radar from '@material-symbols/svg-600/rounded/radar.svg?raw'
import check_circle from '@material-symbols/svg-600/rounded/check_circle-fill.svg?raw'
import warning from '@material-symbols/svg-600/rounded/warning-fill.svg?raw'
import touch from '@material-symbols/svg-600/rounded/touch_app-fill.svg?raw'
import touch_off from '@material-symbols/svg-600/rounded/do_not_touch-fill.svg?raw'
import lock from '@material-symbols/svg-600/rounded/lock-fill.svg?raw'
import refresh from '@material-symbols/svg-600/rounded/refresh.svg?raw'
import search from '@material-symbols/svg-600/rounded/search.svg?raw'
import expand from '@material-symbols/svg-600/rounded/keyboard_arrow_down.svg?raw'
import chevron from '@material-symbols/svg-600/rounded/chevron_right.svg?raw'
import del from '@material-symbols/svg-600/rounded/delete-fill.svg?raw'
import check from '@material-symbols/svg-600/rounded/check.svg?raw'
import add from '@material-symbols/svg-600/rounded/add.svg?raw'
import remove from '@material-symbols/svg-600/rounded/remove.svg?raw'
import image from '@material-symbols/svg-600/rounded/image-fill.svg?raw'
import banner from '@material-symbols/svg-600/rounded/view_agenda-fill.svg?raw'
import carousel from '@material-symbols/svg-600/rounded/view_carousel-fill.svg?raw'
import swipe from '@material-symbols/svg-600/rounded/swipe-fill.svg?raw'
import format_size from '@material-symbols/svg-600/rounded/format_size.svg?raw'
import auto from '@material-symbols/svg-600/rounded/brightness_auto-fill.svg?raw'
import light from '@material-symbols/svg-600/rounded/light_mode-fill.svg?raw'
import dark from '@material-symbols/svg-600/rounded/dark_mode-fill.svg?raw'
import amoled from '@material-symbols/svg-600/rounded/circle-fill.svg?raw'
import link from '@material-symbols/svg-600/rounded/open_in_new.svg?raw'
import forum from '@material-symbols/svg-600/rounded/forum-fill.svg?raw'
import code from '@material-symbols/svg-600/rounded/code.svg?raw'

export const icons = {
  graphic_eq, home, apps, tune, terminal, palette, radar, check_circle, warning, touch, touch_off, lock, refresh, search, expand, chevron, del, check, add, remove, image, banner,
  carousel, swipe, format_size, auto, light, dark, amoled, link, forum, code
}
export type IconName = keyof typeof icons
</script>

<script setup lang="ts">
withDefaults(defineProps<{ name: IconName, size?: number }>(), { size: 24 })
</script>

<template>
  <span class="md-icon" :style="{ width: size + 'px', height: size + 'px' }" aria-hidden="true" v-html="icons[name]" />
</template>

<style>
.md-icon { display: inline-block; flex-shrink: 0; }
.md-icon svg { display: block; width: 100%; height: 100%; fill: currentColor; }
</style>
