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

/// "<key> <on|off>" lines. The key is a package name, or "*" for the global switch.
const APPS: &str = "/data/adb/.config/Spacewar/affinity_apps";

/// True when the kernel's performance and affinity driver is there.
pub fn available() -> bool {
    ["target_pid", "target_named_thread_affinity", "reset"]
        .iter()
        .all(|n| Path::new(&format!("{NODE}/{n}")).exists())
}

/// "on", "off", or "default" when nothing is saved for the key.
pub fn setting(key: &str) -> &'static str {
    let text = fs::read_to_string(APPS).unwrap_or_default();
    match text.lines().find_map(|l| l.split_once(' ').filter(|(k, _)| *k == key)) {
        Some((_, "on")) => "on",
        Some((_, "off")) => "off",
        _ => "default",
    }
}

/// Saves a setting. Refused without the driver, so it cannot be switched on blind.
pub fn set_setting(key: &str, value: &str) -> bool {
    let valid_key = key == "*"
        || (!key.is_empty() && key.chars().all(|c| c.is_ascii_alphanumeric() || c == '.' || c == '_'));
    if !available() || !valid_key || !["on", "off", "default"].contains(&value) {
        return false;
    }
    let mut text: String = fs::read_to_string(APPS)
        .unwrap_or_default()
        .lines()
        .filter(|l| l.split_once(' ').is_some_and(|(k, _)| k != key))
        .map(|l| format!("{l}\n"))
        .collect();
    if value != "default" {
        text.push_str(&format!("{key} {value}\n"));
    }
    let ok = fs::write(APPS, text).is_ok();
    // Re-evaluate a running game on the next loop
    if let Ok(mut applied) = APPLIED.lock() {
        *applied = -1;
    }
    ok
}

/// The app's own choice wins over the global switch, which starts off.
fn enabled_for(pkg: &str) -> bool {
    match setting(pkg) {
        "default" => setting("*") == "on",
        own => own == "on",
    }
}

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
    if !available() {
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
    // Remember the session even when it is not pinned, so it is handled once
    *applied = pid;
    if pid == 0 || !enabled_for(pkg) {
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
    log_info!("affinity", "pkg={pkg} pid={pid} rules={count}");
}
