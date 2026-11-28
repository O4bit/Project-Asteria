#!/usr/bin/env python3
import argparse
import html
import shutil
import subprocess
import tempfile
from pathlib import Path


SLIDES = [
    {
        "file": "01_apod_home.png",
        "store_index": "1.png",
        "readme_name": "screenshot_apod_home.png",
        "title": "Astronomy Picture of the Day",
        "subtitle": "Explore NASA's daily space imagery, stories, and top headlines",
    },
    {
        "file": "02_space_news.png",
        "store_index": "2.png",
        "readme_name": "screenshot_space_news.png",
        "title": "Stay Ahead of Every Mission",
        "subtitle": "Read articles, blogs, and ISS reports from top space publishers",
    },
    {
        "file": "03_satellites_3d.png",
        "store_index": "3.png",
        "readme_name": "screenshot_satellites_3d.png",
        "title": "Track Orbits in Real-Time 3D",
        "subtitle": "Spin a live Earth globe, inspect spacecraft, and open in Maps",
    },
    {
        "file": "04_planet_db.png",
        "store_index": "4.png",
        "readme_name": "screenshot_planet_db.png",
        "title": "Explore Worlds & Deep Sky",
        "subtitle": "Search planets, moons, stars, exoplanets, and cosmic landmarks",
    },
    {
        "file": "05_launches.png",
        "store_index": "5.png",
        "readme_name": "screenshot_launches.png",
        "title": "Live Launch Countdowns",
        "subtitle": "Follow upcoming liftoffs, set reminders, and pin widgets",
    },
    {
        "file": "06_near_earth_objects.png",
        "store_index": "6.png",
        "readme_name": "screenshot_near_earth_objects.png",
        "title": "Monitor Asteroid Flybys",
        "subtitle": "View close approaches, miss distances, and asteroid telemetry",
    },
]


def render_html(slide: dict, screenshot_uri: str, font_uri: str) -> str:
    title = html.escape(slide["title"])
    subtitle = html.escape(slide["subtitle"])
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<style>
  @font-face {{
    font-family: 'Space Grotesk';
    src: url('{font_uri}') format('truetype');
    font-weight: 300 700;
    font-style: normal;
  }}
  * {{
    box-sizing: border-box;
    margin: 0;
    padding: 0;
  }}
  html, body {{
    width: 1080px;
    height: 1920px;
    overflow: hidden;
    background: #0B0B10;
    font-family: 'Space Grotesk', 'Adwaita Sans', 'Noto Sans', sans-serif;
    color: #F4F4F6;
    -webkit-font-smoothing: antialiased;
  }}
  .canvas {{
    width: 1080px;
    height: 1920px;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 88px 72px 56px 72px;
    background: #0B0B10;
  }}
  .header {{
    width: 100%;
    height: 192px;
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-start;
    gap: 14px;
    margin-bottom: 44px;
  }}
  .title {{
    font-size: 56px;
    font-weight: 700;
    line-height: 1.12;
    letter-spacing: -0.02em;
    color: #F4F4F6;
    max-width: 936px;
  }}
  .subtitle {{
    font-size: 27px;
    font-weight: 400;
    line-height: 1.38;
    color: #9A9AA6;
    max-width: 820px;
  }}
  .phone-stage {{
    flex: 1;
    width: 100%;
    display: flex;
    align-items: flex-start;
    justify-content: center;
  }}
  .phone-frame {{
    height: 1540px;
    padding: 16px;
    border-radius: 54px;
    background: #18181F;
    border: 1px solid rgba(255, 255, 255, 0.08);
    box-shadow: 0 28px 64px rgba(0, 0, 0, 0.55);
  }}
  .phone-screen {{
    height: 100%;
    border-radius: 40px;
    overflow: hidden;
    background: #050508;
  }}
  .phone-screen img {{
    display: block;
    height: 100%;
    width: auto;
    object-fit: contain;
  }}
</style>
</head>
<body>
  <div class="canvas">
    <header class="header">
      <h1 class="title">{title}</h1>
      <p class="subtitle">{subtitle}</p>
    </header>
    <div class="phone-stage">
      <div class="phone-frame">
        <div class="phone-screen">
          <img src="{screenshot_uri}" alt="{title}">
        </div>
      </div>
    </div>
  </div>
</body>
</html>
"""


def find_chromium() -> str:
    for candidate in ["/usr/bin/chromium", "/usr/bin/google-chrome", "chromium", "google-chrome"]:
        path = shutil.which(candidate) if "/" not in candidate else candidate
        if path and Path(path).exists():
            return path
    raise FileNotFoundError("Chromium binary not found")


def main():
    parser = argparse.ArgumentParser(description="Render minimal 1080x1920 showcase screenshots via headless Chromium.")
    parser.add_argument("--raw-dir", required=True)
    parser.add_argument("--out-dir", required=True)
    parser.add_argument("--font", default="app/src/main/res/font/space_grotesk_variable.ttf")
    parser.add_argument("--sync-repo", action="store_true", help="Copy rendered showcase images into fastlane/ and images/.")
    args = parser.parse_args()

    raw_dir = Path(args.raw_dir).resolve()
    out_dir = Path(args.out_dir).resolve()
    font_path = Path(args.font).resolve()
    if not font_path.exists():
        raise FileNotFoundError(f"Font file missing: {font_path}")

    out_dir.mkdir(parents=True, exist_ok=True)
    chromium = find_chromium()

    with tempfile.TemporaryDirectory() as tmp:
        tmp_dir = Path(tmp)
        for slide in SLIDES:
            raw_file = raw_dir / slide["file"]
            if not raw_file.exists():
                raise FileNotFoundError(f"Raw screenshot missing: {raw_file}")

            html_path = tmp_dir / f"{slide['file']}.html"
            html_path.write_text(
                render_html(slide, raw_file.as_uri(), font_path.as_uri()),
                encoding="utf-8",
            )
            out_path = out_dir / slide["file"]

            cmd = [
                chromium,
                "--headless=new",
                "--disable-gpu",
                "--hide-scrollbars",
                "--no-sandbox",
                "--window-size=1080,1920",
                "--force-device-scale-factor=1",
                f"--screenshot={out_path}",
                html_path.as_uri(),
            ]
            subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True, timeout=60)
            print(f"Rendered {out_path}")

    if args.sync_repo:
        fastlane_dir = Path("fastlane/metadata/android/en-US/images/phoneScreenshots")
        images_dir = Path("images")
        fastlane_dir.mkdir(parents=True, exist_ok=True)
        images_dir.mkdir(parents=True, exist_ok=True)
        for slide in SLIDES:
            rendered = out_dir / slide["file"]
            shutil.copy2(rendered, fastlane_dir / slide["store_index"])
            shutil.copy2(rendered, images_dir / slide["readme_name"])
        print("Synced rendered screenshots to fastlane/ and images/")


if __name__ == "__main__":
    main()
