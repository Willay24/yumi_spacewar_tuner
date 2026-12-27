import { reactive } from 'vue'
import { exec } from '@/kernelsu'

// level is a percentage; scripts/glyph_torch.sh turns it into the driver's 0-4095
export const glyph = reactive({ ready: false, on: false, level: 50, message: 'Checking…' })

const mock = import.meta.env.DEV || typeof window.ksu === 'undefined'

async function run(args: string): Promise<{ errno: number, stdout: string }> {
  if (mock) return { errno: 0, stdout: args === 'state' ? 'READY 0 50' : '' }
  return await exec(`sh /data/adb/modules/yumi/scripts/glyph_torch.sh ${args}`) as { errno: number, stdout: string }
}

const status = () => glyph.on ? `On at ${glyph.level}%` : 'Off'

export async function loadGlyph() {
  try {
    const [flag, on, level] = (await run('state')).stdout.trim().split(/\s+/)
    glyph.ready = flag === 'READY'
    if (!glyph.ready) { glyph.message = 'No Glyph LED node on this kernel'; return }
    glyph.on = on === '1'
    glyph.level = Number(level)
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
    const args = glyph.on ? `apply 1 ${glyph.level}` : `save ${glyph.level}`
    try { ok = (await run(args)).errno === 0 } catch { ok = false }
  } while (again)
  busy = false
  glyph.message = ok ? status() : 'Could not set the Glyph lights'
}

export async function toggleGlyph(on: boolean): Promise<void> {
  glyph.on = on
  if (on) return applyGlyph()
  try {
    if ((await run(`apply 0 ${glyph.level}`)).errno !== 0) throw new Error()
    glyph.message = status()
  } catch {
    glyph.on = true
    glyph.message = 'Could not set the Glyph lights'
  }
}
