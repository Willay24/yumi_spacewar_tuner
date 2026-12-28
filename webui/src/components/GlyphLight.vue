<!-- Lit Glyph lines for GlyphFill's 370x768 SVG, centred in the strips of the artwork -->
<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'

const props = defineProps<{ fill: number; on: boolean }>()

// Sweep paths in render pixels. from/to = the same ranges as MAP in scripts/glyph_torch.sh, in percent.
const sweeps = [
  { from: 0, to: 4.5, d: 'M800,1496 L800,1500' }, // dot
  { from: 4.5, to: 40.5, d: 'M799.3,1441.0 L799.4,1431.0 L799.3,1419.0 L799.2,1407.0 L799.2,1395.0 L799.2,1383.0 L799.2,1371.0 L799.2,1359.0 L799.2,1347.0 L799.2,1335.0 L799.2,1323.0 L799.2,1311.0 L799.2,1299.0 L799.3,1287.0 L799.6,1277.0 L799.6,1277.0' }, // 8-step strip
  { from: 40.5, to: 50, d: 'M802.0,1185.9 L814.1,1185.4 L826.2,1184.8 L838.2,1183.8 L850.3,1182.4 L862.2,1180.7 L874.1,1178.5 L885.9,1176.1 L897.6,1173.3 L909.3,1170.1 L920.8,1166.6 L932.2,1162.6 L943.4,1158.4 L954.6,1153.8 L965.6,1149.1 L976.4,1143.9 L987.0,1138.4 L997.4,1132.5 L1007.7,1126.3 L1017.7,1119.9 L1027.6,1113.2 L1037.2,1106.2 L1046.6,1098.9 L1055.8,1091.3 L1064.7,1083.4 L1073.4,1075.3 L1081.9,1067.0 L1090.0,1058.3 L1098.0,1049.4 L1105.5,1040.1 L1111.6,1030.1 L1115.5,1018.9 L1116.8,1007.2 L1117.0,995.2 L1117.0,983.2 L1117.0,971.2 L1117.0,959.2 L1117.0,947.2 L1117.0,935.2 L1117.0,923.2 L1117.0,911.2 L1117.0,899.2 L1117.0,887.2 L1117.0,875.2 L1117.0,863.2 L1117.0,851.2 L1117.0,839.2 L1117.0,827.2 L1116.9,815.2 L1116.6,804.2 L1116.5,802.2' }, // right
  { from: 40.5, to: 50, d: 'M802.0,1185.9 L789.9,1185.7 L777.8,1185.0 L765.7,1184.1 L753.7,1182.9 L741.7,1181.2 L729.7,1179.4 L717.9,1177.0 L706.1,1174.2 L694.5,1171.1 L682.9,1167.7 L671.4,1164.0 L660.0,1159.9 L648.8,1155.5 L637.7,1150.6 L626.8,1145.6 L616.0,1140.2 L605.5,1134.4 L595.2,1128.2 L585.0,1121.8 L575.0,1115.2 L565.2,1108.2 L555.6,1101.0 L546.4,1093.4 L537.3,1085.5 L528.5,1077.3 L519.9,1069.1 L511.5,1060.4 L503.5,1051.5 L495.7,1042.2 L489.0,1032.1 L484.5,1020.7 L482.7,1008.6 L482.5,996.5 L482.7,984.5 L482.8,972.5 L482.8,960.5 L482.8,948.5 L482.8,936.5 L482.8,924.5 L482.8,912.5 L482.8,900.5 L482.8,888.5 L482.8,878.5 L482.8,878.5' }, // bottom left
  { from: 50, to: 75, d: 'M482.8,878.5 L482.7,859.0 L482.6,847.0 L482.6,835.0 L482.7,823.0 L482.8,811.0 L482.8,799.0 L482.8,787.0 L482.6,775.0 L482.6,763.0 L482.8,751.0 L482.8,739.0 L482.8,727.0 L482.8,715.0 L482.8,703.0 L482.8,691.0 L482.8,679.0 L482.8,667.0 L482.8,655.0 L482.8,643.0 L482.8,631.0 L482.8,619.0 L482.8,607.0 L482.8,595.0 L482.7,582.9 L483.2,570.1 L485.5,557.0 L490.9,545.3 L498.6,535.0 L507.1,525.3 L515.9,515.9 L524.9,506.7 L533.7,498.4 L541.5,491.7 L549.6,484.9 L559.5,477.2 L569.4,469.6 L579.7,462.5 L590.2,455.7 L600.9,449.4 L611.6,443.2 L622.5,437.3 L633.6,431.9 L644.8,426.9 L656.2,422.4 L667.7,418.1 L679.2,414.2 L690.9,410.7 L702.6,407.5 L714.4,404.6 L726.3,402.1 L738.2,400.1 L750.2,398.4 L762.3,397.1 L774.3,396.0 L786.4,395.2 L798.5,394.9 L810.6,395.2 L822.7,395.8 L834.8,396.8 L846.8,398.0 L858.8,399.6 L870.7,401.7 L882.6,404.0 L894.4,406.6 L906.1,409.6 L917.7,413.2 L929.1,417.1 L940.4,421.1 L951.7,425.6 L962.8,430.4 L973.7,435.5 L984.4,441.0 L995.0,446.9 L1005.4,453.0 L1015.6,459.4 L1025.7,466.1 L1035.5,473.2 L1045.1,480.5 L1054.4,488.2 L1063.6,496.1 L1072.6,504.2 L1081.2,512.7 L1089.5,521.5 L1097.4,530.2 L1100.3,533.5' }, // left and top, one continuous sweep
  { from: 75, to: 87.5, d: 'M927.6,289.2 L934.1,281.6 L941.8,272.4 L949.4,263.1 L957.2,253.9 L965.0,244.9 L972.6,235.6 L980.2,226.3 L988.0,217.1 L995.9,208.1 L1003.6,198.9 L1011.3,189.6 L1019.0,180.4 L1026.7,171.2 L1034.2,161.9 L1042.0,152.8 L1049.8,143.6 L1057.5,134.4 L1064.4,125.9 L1065.7,124.3' }, // diagonal
  { from: 87.5, to: 100, d: 'M637,160 L637,163.5 C637,122 604,89 562.5,89 C521,89 488,122 488,163.5 L488,300.5 C488,342 521,375 562.5,375 C604,375 637,342 637,300.5 L637,260' }, // camera
]

const shown = ref(props.fill)
let velocity = 0, last = 0, frame = 0
const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches

function tick(now: number) {
  const dt = Math.max(0, Math.min((now - last) / 1000, 1 / 30))
  last = now
  const k = 140 // spring stiffness: higher follows the finger faster
  velocity += (k * (props.fill - shown.value) - 2 * Math.sqrt(k) * velocity) * dt
  shown.value += velocity * dt
  if (still || (Math.abs(props.fill - shown.value) < .05 && Math.abs(velocity) < .5)) {
    shown.value = props.fill
    velocity = 0
    frame = 0
  } else frame = requestAnimationFrame(tick)
}

watch(() => props.fill, () => {
  if (frame) return
  last = performance.now()
  frame = requestAnimationFrame(tick)
})
onBeforeUnmount(() => cancelAnimationFrame(frame))

// Every path is measured as 1000 units long (pathLength), whatever its real length
const arcs = computed(() => sweeps.map(s => ({
  d: s.d,
  n: 1000 * Math.min(Math.max((shown.value - s.from) / (s.to - s.from), 0), 1),
})))
</script>

<template>
  <g :class="['light', { dim: !on }]">
    <g class="sweep" transform="scale(.5) translate(-431 -31)">
      <path v-for="a in arcs" v-show="a.n > 0" :key="a.d" :d="a.d" pathLength="1000" :stroke-dasharray="`${a.n} 9999`" />
    </g>
  </g>
</template>

<style scoped>
.light { filter: drop-shadow(0 0 3px #fff); }
.light.dim { filter: none; opacity: .6; }
.sweep { fill: none; stroke: #fff; stroke-width: 16; stroke-linecap: round; stroke-linejoin: round; }
</style>

<style>
/* Replaces GlyphFill's old opacity-faded zone strokes */
.phone > path.led { display: none; }
</style>
