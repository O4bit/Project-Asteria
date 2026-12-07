#!/usr/bin/env python3
import argparse
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path


def find_sdk_tools():
    sdk_dir = Path(os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or Path.home() / "Android" / "Sdk")
    adb = sdk_dir / "platform-tools" / "adb"
    emulator = sdk_dir / "emulator" / "emulator"
    if not adb.exists():
        adb = Path("adb")
    return str(adb), str(emulator)


def run(cmd, check=True, timeout=60):
    return subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, check=check, timeout=timeout)


def adb_cmd(adb, serial, *args, check=True, timeout=60):
    base = [adb]
    if serial:
        base.extend(["-s", serial])
    base.extend(args)
    return run(base, check=check, timeout=timeout)


def list_online_devices(adb):
    res = run([adb, "devices"], check=False)
    devices = []
    for line in res.stdout.splitlines()[1:]:
        parts = line.strip().split()
        if len(parts) >= 2 and parts[1] == "device":
            devices.append(parts[0])
    return devices


def boot_emulator(adb, emulator_bin, avd):
    env = os.environ.copy()
    sdk_root = str(Path(emulator_bin).parent.parent)
    env.setdefault("ANDROID_HOME", sdk_root)
    env.setdefault("ANDROID_SDK_ROOT", sdk_root)
    proc = subprocess.Popen(
        [
            emulator_bin,
            "-avd",
            avd,
            "-no-window",
            "-no-audio",
            "-gpu",
            "swiftshader_indirect",
            "-no-boot-anim",
            "-no-snapshot-save",
        ],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
        env=env,
    )
    deadline = time.time() + 240
    serial = None
    while time.time() < deadline:
        if proc.poll() is not None:
            raise RuntimeError(f"Emulator exited unexpectedly with code {proc.returncode}")
        for dev in list_online_devices(adb):
            if dev.startswith("emulator-"):
                serial = dev
                break
        if serial:
            boot = adb_cmd(adb, serial, "shell", "getprop", "sys.boot_completed", check=False).stdout.strip()
            pm = adb_cmd(adb, serial, "shell", "pm", "path", "android", check=False).returncode
            if boot == "1" and pm == 0:
                time.sleep(3)
                return serial
        time.sleep(2)
    raise TimeoutError("Timed out waiting for emulator to boot")


def get_screen_size(adb, serial):
    out = adb_cmd(adb, serial, "shell", "wm", "size", check=False).stdout
    m = re.search(r"(\d+)x(\d+)", out)
    if m:
        return int(m.group(1)), int(m.group(2))
    return 1080, 2400


def setup_demo_mode(adb, serial):
    adb_cmd(adb, serial, "shell", "input", "keyevent", "82", check=False)
    adb_cmd(adb, serial, "shell", "wm", "dismiss-keyguard", check=False)
    adb_cmd(adb, serial, "shell", "cmd", "uimode", "night", "yes", check=False)
    adb_cmd(adb, serial, "shell", "settings", "put", "global", "sysui_demo_allowed", "1", check=False)
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "enter", check=False)
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "clock", "-e", "hhmm", "1200", check=False)
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "network", "-e", "wifi", "show", "-e", "level", "4", "-e", "mobile", "hide", check=False)
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "battery", "-e", "level", "100", "-e", "plugged", "false", check=False)
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "notifications", "-e", "visible", "false", check=False)
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "status", "-e", "volume", "hide", "-e", "bluetooth", "hide", "-e", "location", "hide", "-e", "alarm", "hide", "-e", "sync", "hide", "-e", "tty", "hide", "-e", "eri", "hide", "-e", "mute", "hide", "-e", "speakerphone", "hide", check=False)


def teardown_demo_mode(adb, serial):
    adb_cmd(adb, serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "exit", check=False)


def dump_ui_nodes(adb, serial):
    adb_cmd(adb, serial, "shell", "rm", "-f", "/sdcard/window_dump.xml", check=False)
    adb_cmd(adb, serial, "shell", "uiautomator", "dump", "/sdcard/window_dump.xml", check=False, timeout=15)
    xml_text = adb_cmd(adb, serial, "shell", "cat", "/sdcard/window_dump.xml", check=False, timeout=10).stdout
    if "<hierarchy" not in xml_text:
        return []
    try:
        root = ET.fromstring(xml_text[xml_text.index("<") :])
        return list(root.iter("node"))
    except ET.ParseError:
        return []


def parse_bounds(bounds_str):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds_str or "")
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2, x1, y1, x2, y2


def find_node_center(adb, serial, labels, exact=True, min_y=0, retries=3):
    wanted = [l.lower() for l in labels]
    for _ in range(retries):
        nodes = dump_ui_nodes(adb, serial)
        for node in nodes:
            text = (node.attrib.get("text") or "").strip().lower()
            desc = (node.attrib.get("content-desc") or "").strip().lower()
            bounds = parse_bounds(node.attrib.get("bounds"))
            if not bounds or bounds[1] < min_y:
                continue
            for w in wanted:
                matched = (text == w or desc == w) if exact else (w in text or w in desc)
                if matched:
                    return bounds[0], bounds[1]
        time.sleep(1.5)
    return None


def tap(adb, serial, x, y):
    adb_cmd(adb, serial, "shell", "input", "tap", str(x), str(y))


def tap_label_or_fallback(adb, serial, labels, fallback_xy, min_y=0, exact=True):
    coords = find_node_center(adb, serial, labels, exact=exact, min_y=min_y, retries=2)
    if coords:
        tap(adb, serial, coords[0], coords[1])
        return True
    tap(adb, serial, fallback_xy[0], fallback_xy[1])
    return False


def dismiss_any_prompt(adb, serial):
    coords = find_node_center(
        adb,
        serial,
        ["While using the app", "Allow", "Dismiss", "Got it", "OK", "Close"],
        exact=True,
        retries=1,
    )
    if coords:
        tap(adb, serial, coords[0], coords[1])
        time.sleep(1.5)


def capture_png(adb, serial, out_path):
    out_path.parent.mkdir(parents=True, exist_ok=True)
    res = subprocess.run([adb, "-s", serial, "exec-out", "screencap", "-p"], stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True, timeout=30)
    out_path.write_bytes(res.stdout)


def main():
    parser = argparse.ArgumentParser(description="Capture raw screenshots from an Android emulator for Project Asteria.")
    parser.add_argument("--apk", default="app/build/outputs/apk/foss/debug/app-foss-debug.apk")
    parser.add_argument("--package", default="space.o4bit.projectasteria.foss")
    parser.add_argument("--avd", default="Medium_Phone_API_37.0")
    parser.add_argument("--serial", default=None)
    parser.add_argument("--out-dir", required=True)
    parser.add_argument("--keep-emulator", action="store_true")
    args = parser.parse_args()

    apk_path = Path(args.apk)
    if not apk_path.exists():
        raise FileNotFoundError(f"APK not found: {apk_path}")

    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    adb, emulator_bin = find_sdk_tools()

    started_emulator = False
    if args.serial:
        serial = args.serial
    else:
        existing_emulators = [dev for dev in list_online_devices(adb) if dev.startswith("emulator-")]
        if existing_emulators:
            serial = existing_emulators[0]
        else:
            print(f"Booting AVD {args.avd}...")
            serial = boot_emulator(adb, emulator_bin, args.avd)
            started_emulator = True

    try:
        setup_demo_mode(adb, serial)
        width, height = get_screen_size(adb, serial)
        nav_y = int(height * 0.925)
        tab_xs = {
            "APOD": int(width * 0.12),
            "News": int(width * 0.31),
            "Satellites": int(width * 0.50),
            "Launches": int(width * 0.69),
            "Planets": int(width * 0.88),
        }

        print(f"Installing {apk_path} on {serial} ({width}x{height})...")
        try:
            adb_cmd(adb, serial, "install", "-r", str(apk_path), timeout=120)
        except subprocess.CalledProcessError:
            adb_cmd(adb, serial, "uninstall", args.package, check=False)
            adb_cmd(adb, serial, "install", str(apk_path), timeout=120)
        adb_cmd(adb, serial, "shell", "pm", "grant", args.package, "android.permission.POST_NOTIFICATIONS", check=False)
        adb_cmd(adb, serial, "shell", "am", "force-stop", args.package, check=False)
        adb_cmd(
            adb,
            serial,
            "shell",
            "am",
            "start",
            "-S",
            "-n",
            f"{args.package}/space.o4bit.projectasteria.MainActivity",
        )

        time.sleep(8)
        dismiss_any_prompt(adb, serial)
        time.sleep(2)

        tap_label_or_fallback(
            adb,
            serial,
            ["Settings"],
            fallback_xy=(int(width * 0.90), int(height * 0.08)),
            exact=True,
        )
        time.sleep(2)
        tap_label_or_fallback(
            adb,
            serial,
            ["Default"],
            fallback_xy=(int(width * 0.25), int(height * 0.34)),
            exact=True,
        )
        time.sleep(2)
        capture_png(adb, serial, out_dir / "06_appearance_settings.png")
        print("Captured 06_appearance_settings.png")

        adb_cmd(adb, serial, "shell", "input", "keyevent", "4")
        time.sleep(2)

        tap_label_or_fallback(
            adb,
            serial,
            ["News"],
            fallback_xy=(tab_xs["News"], nav_y),
            min_y=int(height * 0.80),
        )
        time.sleep(6)
        capture_png(adb, serial, out_dir / "02_space_news.png")
        print("Captured 02_space_news.png")

        tap_label_or_fallback(
            adb,
            serial,
            ["APOD"],
            fallback_xy=(tab_xs["APOD"], nav_y),
            min_y=int(height * 0.80),
        )
        time.sleep(4)
        capture_png(adb, serial, out_dir / "01_apod_home.png")
        print("Captured 01_apod_home.png")

        tap_label_or_fallback(
            adb,
            serial,
            ["Satellites"],
            fallback_xy=(tab_xs["Satellites"], nav_y),
            min_y=int(height * 0.80),
        )
        time.sleep(8)
        capture_png(adb, serial, out_dir / "03_satellites_3d.png")
        print("Captured 03_satellites_3d.png")

        tap_label_or_fallback(
            adb,
            serial,
            ["Planets"],
            fallback_xy=(tab_xs["Planets"], nav_y),
            min_y=int(height * 0.80),
        )
        time.sleep(5)
        capture_png(adb, serial, out_dir / "04_planet_db.png")
        print("Captured 04_planet_db.png")

        tap_label_or_fallback(
            adb,
            serial,
            ["Launches"],
            fallback_xy=(tab_xs["Launches"], nav_y),
            min_y=int(height * 0.80),
        )
        time.sleep(6)
        capture_png(adb, serial, out_dir / "05_launches.png")
        print("Captured 05_launches.png")

    finally:
        teardown_demo_mode(adb, serial)
        if started_emulator and not args.keep_emulator:
            print("Shutting down emulator...")
            adb_cmd(adb, serial, "emu", "kill", check=False)


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(1)
