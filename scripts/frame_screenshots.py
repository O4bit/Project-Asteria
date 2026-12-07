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
        "subtitle": "Spin a live Earth globe, inspect spacecraft, and pin widgets",
    },
    {
        "file": "04_planet_db.png",
        "store_index": "4.png",
        "readme_name": "screenshot_planet_db.png",
        "title": "Celestial Objects Database",
        "subtitle": "Search planets, moons, stars, exoplanets, and deep-sky landmarks",
    },
    {
        "file": "05_launches.png",
        "store_index": "5.png",
        "readme_name": "screenshot_launches.png",
        "title": "Live Launch Countdowns",
        "subtitle": "Follow upcoming liftoffs, set reminders, and pin widgets",
    },
    {
        "file": "06_appearance_settings.png",
        "store_index": "6.png",
        "readme_name": "screenshot_appearance_settings.png",
        "title": "Customizable Cosmic Themes",
        "subtitle": "Personalize frosted glass, Hyperdrive, palettes, and animated skies",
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
    background: #050B1B;
    font-family: 'Space Grotesk', 'Adwaita Sans', 'Noto Sans', sans-serif;
    color: #F4F7FF;
    -webkit-font-smoothing: antialiased;
  }}
  .canvas {{
    position: relative;
    width: 1080px;
    height: 1920px;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 86px 68px 52px 68px;
    background:
      radial-gradient(circle at 22% 18%, rgba(0, 176, 255, 0.16) 0%, rgba(0, 176, 255, 0) 48%),
      radial-gradient(circle at 80% 34%, rgba(158, 123, 255, 0.14) 0%, rgba(158, 123, 255, 0) 45%),
      radial-gradient(circle at 50% 62%, rgba(0, 140, 255, 0.18) 0%, rgba(5, 11, 27, 0) 58%),
      linear-gradient(180deg, #050B1B 0%, #071026 52%, #0A1128 100%);
  }}
  .starfield {{
    position: absolute;
    inset: 0;
    pointer-events: none;
    background-image:
      radial-gradient(1.5px 1.5px at 140px 160px, rgba(255, 255, 255, 0.35), transparent),
      radial-gradient(1px 1px at 910px 210px, rgba(180, 225, 255, 0.4), transparent),
      radial-gradient(1.5px 1.5px at 840px 560px, rgba(255, 255, 255, 0.25), transparent),
      radial-gradient(1px 1px at 120px 780px, rgba(160, 210, 255, 0.3), transparent),
      radial-gradient(1.5px 1.5px at 960px 1180px, rgba(255, 255, 255, 0.28), transparent),
      radial-gradient(1px 1px at 105px 1420px, rgba(200, 220, 255, 0.32), transparent);
  }}
  .header {{
    position: relative;
    z-index: 2;
    width: 100%;
    height: 196px;
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-start;
    gap: 14px;
    margin-bottom: 40px;
  }}
  .title {{
    font-size: 54px;
    font-weight: 700;
    line-height: 1.12;
    letter-spacing: -0.025em;
    color: #F4F7FF;
    max-width: 944px;
    text-shadow: 0 2px 18px rgba(0, 176, 255, 0.14);
  }}
  .subtitle {{
    font-size: 27px;
    font-weight: 400;
    line-height: 1.38;
    color: #A7B7D6;
    max-width: 830px;
  }}
  .phone-stage {{
    position: relative;
    z-index: 2;
    flex: 1;
    width: 100%;
    display: flex;
    align-items: flex-start;
    justify-content: center;
  }}
  .phone-glow {{
    position: relative;
    padding: 2px;
    border-radius: 56px;
    background: linear-gradient(
      145deg,
      rgba(130, 210, 255, 0.32) 0%,
      rgba(158, 123, 255, 0.16) 38%,
      rgba(255, 255, 255, 0.06) 72%,
      rgba(0, 176, 255, 0.18) 100%
    );
    box-shadow:
      0 34px 80px rgba(0, 0, 0, 0.72),
      0 0 72px rgba(0, 176, 255, 0.14);
  }}
  .phone-frame {{
    height: 1544px;
    padding: 15px;
    border-radius: 54px;
    background: linear-gradient(165deg, #161C2C 0%, #0D1220 55%, #121828 100%);
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.12);
  }}
  .phone-screen {{
    height: 100%;
    border-radius: 40px;
    overflow: hidden;
    background: #050814;
    border: 1px solid rgba(255, 255, 255, 0.06);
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
    <div class="starfield"></div>
    <header class="header">
      <h1 class="title">{title}</h1>
      <p class="subtitle">{subtitle}</p>
    </header>
    <div class="phone-stage">
      <div class="phone-glow">
        <div class="phone-frame">
          <div class="phone-screen">
            <img src="{screenshot_uri}" alt="{title}">
          </div>
        </div>
      </div>
    </div>
  </div>
</body>
</html>
"""


def render_feature_graphic_html(
    icon_uri: str,
    apod_uri: str,
    sat_uri: str,
    font_uri: str,
) -> str:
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
    width: 1024px;
    height: 500px;
    overflow: hidden;
    background: #050B1B;
    font-family: 'Space Grotesk', 'Adwaita Sans', 'Noto Sans', sans-serif;
    color: #F4F7FF;
    -webkit-font-smoothing: antialiased;
  }}
  .banner {{
    position: relative;
    width: 1024px;
    height: 500px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 48px 56px;
    background:
      radial-gradient(circle at 18% 30%, rgba(0, 176, 255, 0.22) 0%, rgba(0, 176, 255, 0) 48%),
      radial-gradient(circle at 78% 58%, rgba(158, 123, 255, 0.22) 0%, rgba(158, 123, 255, 0) 50%),
      linear-gradient(135deg, #050B1B 0%, #07122B 55%, #0A1128 100%);
  }}
  .stars {{
    position: absolute;
    inset: 0;
    pointer-events: none;
    background-image:
      radial-gradient(1.5px 1.5px at 85px 72px, rgba(255, 255, 255, 0.42), transparent),
      radial-gradient(1px 1px at 260px 110px, rgba(160, 225, 255, 0.38), transparent),
      radial-gradient(1.5px 1.5px at 440px 64px, rgba(255, 255, 255, 0.3), transparent),
      radial-gradient(1px 1px at 510px 410px, rgba(160, 225, 255, 0.32), transparent),
      radial-gradient(1.5px 1.5px at 140px 430px, rgba(255, 255, 255, 0.25), transparent);
  }}
  .brand {{
    position: relative;
    z-index: 3;
    width: 480px;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 20px;
  }}
  .icon-wrap {{
    width: 104px;
    height: 104px;
    border-radius: 26px;
    overflow: hidden;
    border: 1px solid rgba(255, 255, 255, 0.16);
    box-shadow:
      0 14px 36px rgba(0, 0, 0, 0.55),
      0 0 36px rgba(0, 176, 255, 0.2);
  }}
  .icon-wrap img {{
    width: 100%;
    height: 100%;
    display: block;
    object-fit: cover;
  }}
  .brand-title {{
    font-size: 54px;
    font-weight: 700;
    line-height: 1.05;
    letter-spacing: -0.03em;
    color: #F4F7FF;
  }}
  .brand-tagline {{
    font-size: 23px;
    font-weight: 400;
    line-height: 1.35;
    color: #A9BBE0;
  }}
  .pills {{
    display: flex;
    gap: 10px;
    margin-top: 2px;
  }}
  .pill {{
    padding: 7px 14px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(130, 210, 255, 0.22);
    font-size: 14px;
    font-weight: 600;
    letter-spacing: 0.02em;
    color: #D8ECFF;
  }}
  .preview-stage {{
    position: relative;
    z-index: 2;
    width: 440px;
    height: 500px;
  }}
  .card-phone {{
    position: absolute;
    border-radius: 32px;
    padding: 9px;
    background: linear-gradient(155deg, #1A2338 0%, #0D1322 100%);
    border: 1px solid rgba(155, 215, 255, 0.24);
    box-shadow: 0 24px 52px rgba(0, 0, 0, 0.65);
  }}
  .card-phone-inner {{
    width: 100%;
    height: 100%;
    border-radius: 24px;
    overflow: hidden;
    background: #050814;
  }}
  .card-phone-inner img {{
    width: 100%;
    height: 100%;
    display: block;
    object-fit: cover;
    object-position: top center;
  }}
  .phone-back {{
    width: 222px;
    height: 465px;
    right: 0;
    top: 42px;
    transform: rotate(6deg);
    opacity: 0.94;
  }}
  .phone-front {{
    width: 236px;
    height: 492px;
    left: 16px;
    top: 28px;
    transform: rotate(-4deg);
    box-shadow:
      0 28px 60px rgba(0, 0, 0, 0.78),
      0 0 40px rgba(0, 176, 255, 0.16);
  }}
</style>
</head>
<body>
  <div class="banner">
    <div class="stars"></div>
    <div class="brand">
      <div class="icon-wrap">
        <img src="{icon_uri}" alt="Project Asteria">
      </div>
      <h1 class="brand-title">Project Asteria</h1>
      <p class="brand-tagline">Explore the Cosmos &bull; FOSS Space Explorer</p>
      <div class="pills">
        <span class="pill">NASA APOD</span>
        <span class="pill">3D Satellites</span>
        <span class="pill">Launches</span>
      </div>
    </div>
    <div class="preview-stage">
      <div class="card-phone phone-back">
        <div class="card-phone-inner">
          <img src="{sat_uri}" alt="3D Satellites">
        </div>
      </div>
      <div class="card-phone phone-front">
        <div class="card-phone-inner">
          <img src="{apod_uri}" alt="APOD Home">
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


def render_screenshot(chromium: str, html_path: Path, out_path: Path, width: int, height: int):
    cmd = [
        chromium,
        "--headless=new",
        "--disable-gpu",
        "--hide-scrollbars",
        "--no-sandbox",
        f"--window-size={width},{height}",
        "--force-device-scale-factor=1",
        f"--screenshot={out_path}",
        html_path.as_uri(),
    ]
    subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True, timeout=60)
    print(f"Rendered {out_path}")


def main():
    parser = argparse.ArgumentParser(description="Render 1080x1920 showcase screenshots and 1024x500 feature graphic via headless Chromium.")
    parser.add_argument("--raw-dir", required=True)
    parser.add_argument("--out-dir", required=True)
    parser.add_argument("--font", default="app/src/main/res/font/space_grotesk_variable.ttf")
    parser.add_argument("--icon", default="app/src/main/ic_launcher-playstore.png")
    parser.add_argument("--sync-repo", action="store_true", help="Copy rendered images into fastlane/, play listings, and images/.")
    args = parser.parse_args()

    raw_dir = Path(args.raw_dir).resolve()
    out_dir = Path(args.out_dir).resolve()
    font_path = Path(args.font).resolve()
    icon_path = Path(args.icon).resolve()
    if not font_path.exists():
        raise FileNotFoundError(f"Font file missing: {font_path}")
    if not icon_path.exists():
        raise FileNotFoundError(f"Icon file missing: {icon_path}")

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
            render_screenshot(chromium, html_path, out_path, 1080, 1920)

        apod_raw = raw_dir / "01_apod_home.png"
        sat_raw = raw_dir / "03_satellites_3d.png"
        fg_html_path = tmp_dir / "featureGraphic.html"
        fg_html_path.write_text(
            render_feature_graphic_html(
                icon_path.as_uri(),
                apod_raw.as_uri(),
                sat_raw.as_uri(),
                font_path.as_uri(),
            ),
            encoding="utf-8",
        )
        fg_out_path = out_dir / "featureGraphic.png"
        render_screenshot(chromium, fg_html_path, fg_out_path, 1024, 500)

    if args.sync_repo:
        fastlane_dir = Path("fastlane/metadata/android/en-US/images/phoneScreenshots")
        fastlane_images_dir = Path("fastlane/metadata/android/en-US/images")
        play_fg_dir = Path("app/src/main/play/listings/en-US/graphics/feature-graphic")
        images_dir = Path("images")
        fastlane_dir.mkdir(parents=True, exist_ok=True)
        fastlane_images_dir.mkdir(parents=True, exist_ok=True)
        play_fg_dir.mkdir(parents=True, exist_ok=True)
        images_dir.mkdir(parents=True, exist_ok=True)
        for slide in SLIDES:
            rendered = out_dir / slide["file"]
            shutil.copy2(rendered, fastlane_dir / slide["store_index"])
            shutil.copy2(rendered, images_dir / slide["readme_name"])
        shutil.copy2(out_dir / "featureGraphic.png", fastlane_images_dir / "featureGraphic.png")
        shutil.copy2(out_dir / "featureGraphic.png", play_fg_dir / "feature-graphic.png")
        print("Synced rendered screenshots and feature graphic to fastlane/, play listings, and images/")


if __name__ == "__main__":
    main()
