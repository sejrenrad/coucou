"""Takes the screenshots of the README and the website, in the real app, on a running emulator.

Usage: python3 tools/screenshots.py app-debug.apk   (writes screenshots/en/*.webp and screenshots/fr/*.webp)
The APK must be a debug one: the demo counters are copied into its private folder.
It also checks that the widgets of the home screen change at midnight.
If a step fails, screenshots-debug/ holds what was on the screen.
"""
import io, json, re, subprocess, sys, time
import xml.etree.ElementTree as ET
from datetime import date, timedelta
from html import escape
from pathlib import Path
from PIL import Image, ImageStat

ROOT = Path(__file__).parent.parent
OUT, DEBUG = ROOT / "screenshots", ROOT / "screenshots-debug"
APP = "app.coucou"

# What the script looks for, in each language.
TEXTS = {
    "en": dict(locale="en-US", wedding="1 day until 20 years of marriage", empty="What are you counting?", save="Save",
               pin="Put on home screen", editor="How to write it", late="20 years of marriage, today!"),
    "fr": dict(locale="fr-FR", wedding="1 jour avant 20 ans de mariage", empty="Que voulez-vous compter ?", save="Enregistrer",
               pin="Mettre sur l’accueil", editor="Comment l’écrire", late="20 ans de mariage, aujourd’hui !"),
}


def demo(lang):
    """Invented counters, with dates chosen so that the pictures say the same thing every day."""
    today, fr = date.today(), lang == "fr"
    def ago(years=0, days=0):
        d = today - timedelta(days=days)
        return d.replace(year=d.year - years, day=min(d.day, 28) if d.month == 2 else d.day)
    tomorrow = today + timedelta(days=1)
    def counter(id, day, words, **more):
        return dict(id=id, day=(day - date(1970, 1, 1)).days, words=words[fr], **more)
    return [
        counter("wedding", tomorrow.replace(year=tomorrow.year - 20), ("of marriage", "de mariage"), kind="MILESTONE"),
        counter("christmas", date(2020, 12, 25), ("Christmas", "Noël"), kind="UNTIL", yearly=True, tint="LEAF"),
        counter("house", ago(years=8, days=40), ("in this house", "dans cette maison"), kind="SINCE", writing="ROUNDED", tint="SKY"),
        counter("holidays", today + timedelta(days=47), ("the holidays", "les vacances"), kind="UNTIL", writing="FULL", tint="BRICK"),
        counter("smoking", ago(days=212), ("without smoking", "sans fumer"), kind="SINCE", tint="NIGHT"),
        counter("cat", ago(years=3, days=133), ("with Olive the cat", "avec Olive le chat"), kind="SINCE", writing="FULL", tint="LILAC"),
    ]


def adb(*args, data=None, check=True):
    return subprocess.run(["adb", *args], input=data, stdout=subprocess.PIPE, check=check, timeout=90).stdout


def shell(cmd, **kw):
    return adb("shell", cmd, **kw).decode("utf-8", "replace")


def screen():
    return Image.open(io.BytesIO(adb("exec-out", "screencap", "-p"))).convert("RGB")


def settled(timeout=20):
    """Waits until two pictures in a row are the same."""
    end, before = time.time() + timeout, screen()
    while time.time() < end:
        time.sleep(.5)
        now = screen()
        if now.tobytes() == before.tobytes():
            return now
        before = now
    return before


def plain(text):
    return re.sub(r"\s+", " ", text or "").strip()


def nodes():
    raw = shell("uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; cat /sdcard/ui.xml; rm -f /sdcard/ui.xml", check=False)
    try:
        return list(ET.fromstring(raw[raw.index("<?xml"):]).iter("node"))
    except (ValueError, ET.ParseError):
        return []


def find(label):
    """Centre of the first element with this text or description, or None."""
    for n in nodes():
        if plain(label).lower() in (plain(n.get("text")).lower(), plain(n.get("content-desc")).lower()):
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
            return (x1 + x2) // 2, (y1 + y2) // 2


def wait(label, timeout=30):
    end = time.time() + timeout
    while time.time() < end:
        if at := find(label):
            return at
        time.sleep(.4)
    raise TimeoutError(f"“{label}” never appeared")


def tap(at):
    shell(f"input tap {at[0]} {at[1]}")


def on_screen():
    """All the texts on the screen, as one line."""
    return plain(" ".join(n.get("text") or "" for n in nodes()))


def wait_text(text, timeout=30):
    """A widget is made of several texts: this looks for them one after the other."""
    end, seen = time.time() + timeout, ""
    while time.time() < end:
        seen = on_screen()
        if text in seen:
            return
        time.sleep(.4)
    raise TimeoutError(f"“{text}” is not on the screen, which says: {seen}")


def fill(lang, counters):
    """Puts these counters in the app. The widgets already on the home screen keep theirs."""
    shell(f"am force-stop {APP}")
    text = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n<string name=\"all\">" + escape(json.dumps(counters)) + "</string>\n</map>\n"
    adb("push", str(write(DEBUG / "counters.xml", text)), "/data/local/tmp/counters.xml")
    shell(f"run-as {APP} mkdir -p shared_prefs")
    shell(f"cat /data/local/tmp/counters.xml | run-as {APP} sh -c 'cat > shared_prefs/counters.xml'")
    shell(f"cmd locale set-app-locales {APP} --user 0 --locales {TEXTS[lang]['locale']}")


def write(path, text):
    path.write_text(text, encoding="utf-8")
    return path


def start(counter=None):
    shell(f"am start -W -n {APP}/.MainActivity --activity-clear-task" + (f" --es counter {counter}" if counter else ""))


def home():
    shell("input keyevent KEYCODE_HOME")
    time.sleep(1.5)


def widgets_page(lang):
    """The home screen, on the page with the widgets: the launcher adds one when the first is full."""
    home()
    for _ in range(3):
        if TEXTS[lang]["wedding"] in on_screen():
            return
        w, h = screen().size
        shell(f"input swipe {int(w * .85)} {h // 2} {int(w * .15)} {h // 2} 200")
        time.sleep(1.5)
    raise TimeoutError(f"No widgets on the home screen, which says: {on_screen()}")


def save(lang, name):
    tidy()
    picture = settled()
    if max(ImageStat.Stat(picture).stddev) < 8:
        raise RuntimeError(f"{name}: the picture is blank")
    (OUT / lang).mkdir(exist_ok=True)
    picture.resize((540, round(540 * picture.height / picture.width)), Image.LANCZOS).save(OUT / lang / f"{name}.webp", quality=90, method=6)
    print(f"{lang}/{name}.webp", flush=True)


def empty(lang):
    fill(lang, [])
    start()
    wait(TEXTS[lang]["empty"])
    save(lang, "empty")


def board(lang):
    fill(lang, demo(lang))
    start()
    wait(TEXTS[lang]["wedding"])
    save(lang, "board")


def editor(lang):
    fill(lang, demo(lang))
    start("wedding")
    wait(TEXTS[lang]["wedding"])
    wait(TEXTS[lang]["editor"])
    save(lang, "editor")


def widgets(lang):
    """Places the widgets with the button of the app, once: in the next language, they only change their words."""
    counters = demo(lang)
    fill(lang, counters)
    start()
    wait(TEXTS[lang]["wedding"])
    for c in counters:
        if c["id"] in placed:
            continue
        start(c["id"])
        tap(wait(TEXTS[lang]["pin"]))
        tap(wait("Add to home screen"))
        placed.add(c["id"])
        time.sleep(3)
    widgets_page(lang)
    save(lang, "home")


def midnight(lang):
    """The day changes while the phone shows its home screen: the widget must follow by itself."""
    adb("root", check=False)
    time.sleep(3)
    adb("wait-for-device")
    shell("settings put global auto_time 0")
    widgets_page(lang)
    shell(f"date {date.today():%m%d}2359{date.today():%Y}.40")
    time.sleep(8)
    wait_text(TEXTS[lang]["wedding"], 5)
    began = time.time()
    wait_text(TEXTS[lang]["late"], 240)
    print(f"The widgets changed {time.time() - began:.0f} s after 23:59:50", flush=True)


def prepare(apk):
    adb("install", "-r", "-g", apk)
    for s in ("secure immersive_mode_confirmations confirmed", "global window_animation_scale 0", "global transition_animation_scale 0",
              "global animator_duration_scale 0", "global sysui_demo_allowed 1"):
        shell(f"settings put {s}")


def tidy():
    """A tidy status bar: same time, full battery, no notification. Android sometimes forgets it on the way."""
    for c in ("enter", "clock -e hhmm 1000", "battery -e level 100 -e plugged false", "network -e mobile hide",
              "notifications -e visible false"):
        shell(f"am broadcast -a com.android.systemui.demo -e command {c}")


if __name__ == "__main__":
    for d in (OUT, DEBUG):
        d.mkdir(exist_ok=True)
    prepare(sys.argv[1])
    placed, failed = set(), []
    scenes = [(s, lang) for lang in TEXTS for s in (empty, board, editor, widgets)] + [(midnight, "fr")]
    for scene, lang in scenes:
        for attempt in (1, 2):
            try:
                scene(lang)
                break
            except Exception as e:
                name = f"{scene.__name__}-{lang}-{attempt}"
                print(f"::warning::{name}: {e}", flush=True)
                screen().save(DEBUG / f"{name}.png")
                write(DEBUG / f"{name}.txt", shell("uiautomator dump /sdcard/ui.xml; cat /sdcard/ui.xml; logcat -d -t 400", check=False))
        else:
            failed.append(f"{scene.__name__} ({lang})")
    # Not published, only there to look at: small widgets, on a screen with very low cells, then with very narrow ones.
    for name, change in (("low", "density 700"), ("narrow", "size 560x2400")):
        shell(f"wm {change}")
        time.sleep(6)
        home()
        w, h = screen().size
        shell(f"input swipe {int(w * .85)} {h // 2} {int(w * .15)} {h // 2} 200")
        time.sleep(1.5)
        settled().save(DEBUG / f"{name}.png")
        shell(f"wm {change.split()[0]} reset")
    if failed:
        sys.exit("Failed: " + ", ".join(failed))
