import { reactive } from 'vue'
import { exec } from '@/kernelsu'

// level (brightness) and fill are percentages; scripts/glyph_torch.sh turns it into the driver's 0-4095
export const glyph = reactive({ ready: false, on: false, level: 50, fill: 100, red: false, message: 'Checking…' })

const mock = import.meta.env.DEV || typeof window.ksu === 'undefined'

async function run(args: string): Promise<{ errno: number, stdout: string }> {
  if (mock) return { errno: 0, stdout: args === 'state' ? 'READY 0 50 100 0' : '' }
  return await exec(`sh /data/adb/modules/yumi/scripts/glyph_torch.sh ${args}`) as { errno: number, stdout: string }
}

const status = () => glyph.on ? `On at ${glyph.level}%, ${glyph.fill}% filled` : 'Off'

export async function loadGlyph() {
  try {
    const [flag, on, level, fill, red] = (await run('state')).stdout.trim().split(/\s+/)
    glyph.ready = flag === 'READY'
    if (!glyph.ready) { glyph.message = 'No Glyph LED node on this kernel'; return }
    glyph.on = on === '1'
    glyph.level = Number(level)
    glyph.fill = Number(fill)
    glyph.red = red === '1'
    glyph.message = status()
  } catch {
    glyph.ready = false
    glyph.message = 'Could not run the script'
  }
}

// One write at a time. While the slider is dragged only the newest value is sent
let busy = false
let again = false

export async function applyGlyph(): Promise<void> {
  if (busy) { again = true; return }
  busy = true
  let ok = true
  do {
    again = false
    const level = glyph.level
    const args = glyph.on ? `apply 1 ${glyph.level} ${glyph.fill}` : `save ${glyph.level} ${glyph.fill}`
    try {
      ok = (await run(args)).errno === 0
      if (glyph.red) ok = (await run(`red 1 ${level}`)).errno === 0 && ok
    } catch { ok = false }
  } while (again)
  busy = false
  glyph.message = ok ? status() : 'Could not set the Glyph lights'
}

export async function toggleGlyph(on: boolean): Promise<void> {
  glyph.on = on
  if (on) return applyGlyph()
  try {
    if ((await run(`apply 0 ${glyph.level} ${glyph.fill}`)).errno !== 0) throw new Error()
    glyph.message = status()
  } catch {
    glyph.on = true
    glyph.message = 'Could not set the Glyph lights'
  }
}

export async function toggleRed(on: boolean): Promise<void> {
  glyph.red = on
  try {
    if ((await run(`red ${on ? 1 : 0} ${glyph.level}`)).errno !== 0) throw new Error()
  } catch {
    glyph.red = !on
    glyph.message = 'Could not set the red dot'
  }
}
