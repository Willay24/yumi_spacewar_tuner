//! CPU frequency caps through the nt_thermal_interface `tuner_cpu_limits` node.

use std::fs;
use std::io;
use super::android_ffi::Logger;

const NODE: &str = "/sys/class/thermal/thermal_message/tuner_cpu_limits";
const CPUFREQ_DIR: &str = "/sys/devices/system/cpu/cpufreq";

// Lowest fraction of cpuinfo_max_freq per cluster, little first. Taken from
// the last two tiers of the Spacewar thermal-engine.conf.
const FLOORS: [f32; 3] = [0.70, 0.55, 0.55];
const CRITICAL_FLOORS: [f32; 3] = [0.52, 0.40, 0.42];

pub struct QcomCpuCap {
    pub available: bool,
    /// (first cpu of the policy, cpuinfo_max_freq in kHz), little first.
    policies: Vec<(u32, u32)>,
    intensity: f32,
}

impl QcomCpuCap {
    pub fn new(logger: &Logger) -> Self {
        let mut policies = Vec::new();
        if let Ok(entries) = fs::read_dir(CPUFREQ_DIR) {
            for entry in entries.flatten() {
                let name = entry.file_name().to_string_lossy().into_owned();
                let Some(cpu) = name.strip_prefix("policy").and_then(|s| s.parse().ok()) else {
                    continue;
                };
                if let Some(max) = fs::read_to_string(entry.path().join("cpuinfo_max_freq"))
                    .ok()
                    .and_then(|s| s.trim().parse().ok())
                {
                    policies.push((cpu, max));
                }
            }
        }
        policies.sort_unstable();
        let available = fs::metadata(NODE).is_ok() && !policies.is_empty();
        if available {
            logger.info(&format!("Actuator: tuner_cpu_limits, policies {:?}", policies));
        }
        QcomCpuCap { available, policies, intensity: 0.0 }
    }

    pub fn cap_khz(max_khz: u32, cluster: usize, intensity: f32, critical: bool) -> u32 {
        let floors = if critical { &CRITICAL_FLOORS } else { &FLOORS };
        let floor = floors[cluster.min(floors.len() - 1)];
        let ratio = 1.0 - intensity.clamp(0.0, 1.0) * (1.0 - floor);
        (max_khz as f32 * ratio) as u32
    }

    /// Call every control tick: the kernel drops the cap after 10 s of silence.
    pub fn apply(&mut self, target: f32, critical: bool) -> io::Result<()> {
        if !self.available {
            return Ok(());
        }
        // Same smoothing as the cooling devices; critical engages immediately.
        let target = if critical { target.max(0.75) } else { target };
        if critical {
            self.intensity = target;
        } else {
            self.intensity += (target - self.intensity) * super::constants::SMOOTHING_ALPHA;
        }
        if self.intensity < super::constants::COOLING_FLOOR {
            self.intensity = 0.0;
        }
        for (cluster, &(cpu, max)) in self.policies.iter().enumerate() {
            let khz = Self::cap_khz(max, cluster, self.intensity, critical);
            fs::write(NODE, format!("cpu{} {}", cpu, khz))?;
        }
        Ok(())
    }

    pub fn release(&mut self) -> io::Result<()> {
        self.intensity = 0.0;
        if self.available {
            for &(cpu, max) in &self.policies {
                fs::write(NODE, format!("cpu{} {}", cpu, max))?;
            }
        }
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn caps_stay_between_floor_and_max() {
        assert_eq!(QcomCpuCap::cap_khz(1_000_000, 0, 0.0, false), 1_000_000);
        assert!(QcomCpuCap::cap_khz(1_000_000, 0, 1.0, false).abs_diff(700_000) <= 1);
        assert!(QcomCpuCap::cap_khz(1_000_000, 5, 9.0, true).abs_diff(420_000) <= 1);
    }
}
