#!/bin/sh
# Puts the website together in _site/: the page (site/), its typefaces, the icon, the screenshots and the pictures of the styles.
# Run it after the tests (app/build/pictures/site) and tools/screenshots.py. Needs rsvg-convert and python3 with PIL.
set -e
cd "$(dirname "$0")/.."
rm -rf _site && mkdir -p _site/fonts
cp -r site/. _site/
cp -r screenshots _site/screenshots
cp app/src/main/assets/fonts/figtree.ttf app/src/main/assets/fonts/instrument-serif.ttf _site/fonts/
cp docs/icon.svg _site/icon.svg
rsvg-convert -w 512 docs/icon.svg -o _site/icon.png
python3 - <<'PY'
from pathlib import Path
from PIL import Image
made = Path("app/build/pictures/site")
for png in made.rglob("*.png"):
    to = Path("_site") / png.relative_to(made).with_suffix(".webp")
    to.parent.mkdir(parents=True, exist_ok=True)
    Image.open(png).save(to, quality=80, method=6)
# What other websites show with a link to this one.
styles = Image.open(made / "styles-en.png")
styles = styles.resize((1140, round(1140 * styles.height / styles.width)), Image.LANCZOS)
card = Image.new("RGB", (1200, 630), "#14183a")
card.paste(styles, (30, (630 - styles.height) // 2), styles)
card.save("_site/card.jpg", quality=88)
PY
# A missing picture must stop the build, not show up as a hole in the page.
for f in $(grep -ohE '(screenshots|strips)/[a-z]+/[a-z]+\.webp|styles-[a-z]+\.webp' site/index.html README.md README.fr.md | sort -u); do
  for g in "$f" "$(echo "$f" | sed 's#/en/#/fr/#')"; do test -s "_site/$g" || { echo "Missing: $g"; exit 1; }; done
done
echo "_site/ is ready, $(du -sh _site | cut -f1)"
