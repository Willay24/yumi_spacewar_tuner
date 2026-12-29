import { reactive } from 'vue'
import { exec } from '@/kernelsu'

// glove and charger are 0/1. edge: 0 off, 1 USB on the right, 2 USB on the left
export const touch = reactive({ linked: false, scanning: false, message: 'Tap Scan to check your kernel', on: false, extras: false, glove: 0, charger: 0, edge: 0, game: 0, deadzone: 0, slop: 0, retap: 0 })

const mock = import.meta.env.DEV || typeof window.ksu === 'undefined'

async function run(args: string): Promise<{ errno: number, stdout: string }> {
  if (mock) return { errno: 0, stdout: args === 'scan' ? 'LINKED 1' : '' }
  return await exec(`sh /data/adb/modules/yumi/scripts/touch.sh ${args}`) as { errno: number, stdout: string }
}

function read(out: string) {
  const [flag, extras, on, ...values] = out.trim().split(/\s+/)
  touch.linked = flag === 'LINKED'
  if (!touch.linked) return
  touch.message = 'Nothing Touch nodes detected'
  // No saved settings yet means it has never been switched on
  touch.extras = extras === '1'
  touch.on = on === '1'
  const [glove = 0, charger = 0, edge = 0, game = 0, deadzone = 0, slop = 0, retap = 0] = values.map(Number)
  Object.assign(touch, { glove, charger, edge, game, deadzone, slop, retap })
}

export async function loadTouch() {
  try { read((await run('state')).stdout) } catch { /* stays locked */ }
}

export async function scanTouch() {
  touch.scanning = true
  try {
    read((await run('scan')).stdout)
    if (!touch.linked) touch.message = 'Not supported by this kernel'
  } catch {
    touch.linked = false
    touch.message = 'Scan failed'
  } finally {
    touch.scanning = false
  }
}

// One write at a time, so quick taps cannot interleave in the driver
let queue: Promise<unknown> = Promise.resolve()

export function applyTouch(): Promise<boolean> {
  const args = `apply ${Number(touch.on)} ${touch.glove} ${touch.charger} ${touch.edge} ${touch.game} ${touch.deadzone} ${touch.slop} ${touch.retap}`
  const result = queue.then(async () => {
    try {
      const { errno } = await run(args)
      touch.message = errno === 0 ? 'Settings applied' : 'Could not apply settings'
      return errno === 0
    } catch {
      touch.message = 'Could not apply settings'
      return false
    }
  })
  queue = result
  return result
}
