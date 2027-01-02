//! Spacewar: feed the kernel's named thread affinity driver (nothing_performance)
//! for the game sysdaemon reports, and reset it when the session ends.

use crate::log_info;
use std::fs;
use std::path::Path;
use std::sync::Mutex;

const NODE: &str = "/proc/nt_named_thread_affinity";
const RULES: &str = "/data/adb/.config/Spacewar/affinity_rules";

/// Written once if there is no rules file. CPUs 4-7 are the A78 cores.
const DEFAULT_RULES: &str = "\
# package thread-name cpus    (* = every game; an empty file turns this off)
# Thread names match as substrings, 15 characters at most, 16 rules per game.
* UnityMain 4-7
* UnityGfx 4-7
* GameThread 4-7
* RenderThread 4-7
* RHIThread 4-7
";

/// PID last written to the kernel: -1 = unknown (daemon just started), 0 = none.
static APPLIED: Mutex<i32> = Mutex::new(-1);

fn rules_for(pkg: &str) -> Vec<(String, String)> {
    let text = fs::read_to_string(RULES).unwrap_or_else(|_| {
        let _ = fs::write(RULES, DEFAULT_RULES);
        DEFAULT_RULES.to_string()
    });
    let mut rules: Vec<(String, String)> = Vec::new();
    // Package lines go second, so they replace a "*" rule for the same thread
    for wanted in ["*", pkg] {
        for line in text.lines().filter(|l| !l.trim_start().starts_with('#')) {
            let mut f = line.split_whitespace();
            if let (Some(p), Some(name), Some(cpus)) = (f.next(), f.next(), f.next())
                && p == wanted
                && name.len() <= 15
            {
                rules.retain(|(n, _)| n != name);
                rules.push((name.to_string(), cpus.to_string()));
            }
        }
    }
    rules.truncate(16);
    rules
}

pub fn sync(session: Option<(&str, i32)>) {
    if !Path::new(NODE).exists() {
        return;
    }
    let (pkg, pid) = match session {
        Some((pkg, pid)) if pid > 0 => (pkg, pid),
        _ => ("", 0),
    };
    let Ok(mut applied) = APPLIED.lock() else {
        return;
    };
    if *applied == pid {
        return;
    }
    let _ = fs::write(format!("{NODE}/reset"), "1");
    *applied = 0;
    if pid == 0 {
        return;
    }
    let rules = rules_for(pkg);
    // The PID goes first: writing it clears any earlier rules
    if rules.is_empty() || fs::write(format!("{NODE}/target_pid"), pid.to_string()).is_err() {
        return;
    }
    let count = rules
        .iter()
        .filter(|(name, cpus)| {
            fs::write(format!("{NODE}/target_named_thread_affinity"), format!("{name} {cpus}"))
                .is_ok()
        })
        .count();
    *applied = pid;
    log_info!("affinity", "pkg={pkg} pid={pid} rules={count}");
}
