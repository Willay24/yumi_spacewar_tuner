//! Spacewar-only operations for the manager, so it needs no root grant.
//! A fixed list on purpose: never pass caller text to a shell.

use std::fs;
use std::path::Path;
use std::process::{Command, Stdio};

const SCRIPTS: &str = "/data/adb/modules/Spacewar/scripts";
const QC: &str = "/sys/class/qcom-battery";

/// Returns "<exit code>\n<output>".
pub fn exec(op: &str, args: &str) -> String {
    let (code, out) = match op {
        "touch" | "glyph_torch" | "oem_fix" => script(op, args),
        "slowcharge" => write_flag("slowcharge_en", args),
        "powershare" => write_flag("wireless_boost_en", args),
        "wakeups" => (0, wakeups()),
        // "<driver present> <saved setting>" for a package or "*"
        "nt_get" => {
            let present = u8::from(crate::spacewar_affinity::available());
            (0, format!("{present} {}", crate::spacewar_affinity::setting(args)))
        }
        "nt_set" => {
            let ok = args
                .split_once(' ')
                .is_some_and(|(k, v)| crate::spacewar_affinity::set_setting(k, v));
            (i32::from(!ok), String::new())
        }
        "exists" => {
            let ok = (args.starts_with("/sys/") || args.starts_with("/proc/"))
                && !args.contains("..")
                && Path::new(args).exists();
            (i32::from(!ok), String::new())
        }
        _ => (127, String::new()),
    };
    format!("{code}\n{out}")
}

fn script(name: &str, args: &str) -> (i32, String) {
    let args: Vec<&str> = args.split_whitespace().collect();
    if !args.iter().all(|a| a.chars().all(|c| c.is_ascii_alphanumeric() || c == '_')) {
        return (126, String::new());
    }
    match Command::new("/system/bin/sh")
        .arg(format!("{SCRIPTS}/{name}.sh"))
        .args(args)
        .stdin(Stdio::null())
        .output()
    {
        Ok(o) => (o.status.code().unwrap_or(1), String::from_utf8_lossy(&o.stdout).into_owned()),
        Err(_) => (1, String::new()),
    }
}

fn write_flag(node: &str, value: &str) -> (i32, String) {
    if value != "0" && value != "1" {
        return (126, String::new());
    }
    let ok = fs::write(format!("{QC}/{node}"), value).is_ok();
    (i32::from(!ok), String::new())
}

fn wakeups() -> String {
    let read = |p: std::path::PathBuf| fs::read_to_string(p).unwrap_or_default().trim().to_string();
    let Ok(dir) = fs::read_dir("/sys/class/wakeup") else {
        return String::new();
    };
    dir.flatten()
        .map(|e| format!("{}|{}\n", read(e.path().join("name")), read(e.path().join("total_time_ms"))))
        .collect()
}
