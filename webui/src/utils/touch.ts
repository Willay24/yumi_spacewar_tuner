import { reactive } from 'vue'
import { exec } from '@/kernelsu'

export type Profile = 'default' | 'gaming'

// sens/tol/edge are the Gaming profile's values; Default leaves the panel stock
export const touch = reactive({ linked: false, scanning: false, message: 'Tap Scan to check your kernel', on: false, sens: 3, tol: 2, edge: 1, profile: 'default' as Profile })

const mock = import.meta.env.DEV || typeof window.ksu === 'undefined'

async function run(args: string): Promise<{ errno: number, stdout: string }> {
  if (mock) return { errno: 0, stdout: args === 'scan' ? 'LINKED' : '' }
  return await exec(`sh /data/adb/modules/yumi/scripts/touch.sh ${args}`) as { errno: number, stdout: string }
}

function read(out: string) {
  const [flag, on, sens, tol, edge, profile, live] = out.trim().split(/\s+/)
  touch.linked = flag === 'LINKED'
  if (!touch.linked) return
  touch.message = 'Nothing Touch nodes detected'
  // No saved settings yet means it has never been switched on
  touch.on = on === '1'
  if (edge !== undefined) Object.assign(touch, { sens: Number(sens), tol: Number(tol), edge: Number(edge) })
  touch.profile = profile === 'gaming' ? 'gaming' : 'default'
  if (touch.on && touch.profile === 'gaming' && live === '0') touch.message = 'Gaming profile is not active, switch it on again'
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
  const args = `apply ${Number(touch.on)} ${touch.sens} ${touch.tol} ${touch.edge} ${touch.profile}`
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
