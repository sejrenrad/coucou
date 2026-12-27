"""Takes the screenshots of the READMEs and the website, in the real app, on a running emulator.

Usage: python3 tools/screenshots.py app-debug.apk Coucou.apk en       writes screenshots/en/*.webp ("fr" does the same in French)
       python3 tools/screenshots.py app-debug.apk Coucou.apk checks   tries what those pictures do not show
The first APK is a debug one: the demo counters are copied into its private folder, and it brings the wallpaper.
The checks: a widget taken from the list of the launcher asks for its counter, the widgets follow the language of the app, they all
change at midnight, and the second APK, the one that people download, can be installed and opened. They also leave pictures to be
looked at in screenshots-debug/ (big letters, dark theme, phone on its side…), next to what was on the screen when a step failed.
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
LAUNCHER = "com.google.android.apps.nexuslauncher"

# What the script looks for, in each language.
TEXTS = {
    "en": dict(locale="en-US", wedding="1 day until 20 years of marriage", late="20 years of marriage, today!", last="until summer",
               empty="What are you counting?", pin="Put on home screen", settings="Settings", date="Start date", words="Words after the number",
               families={"Dials": "Circle", "Lines": "Line", "Pictures": "Horizon"}),
    "fr": dict(locale="fr-FR", wedding="1 jour avant 20 ans de mariage", late="20 ans de mariage, aujourd’hui !", last="avant l’été",
               empty="Que voulez-vous compter ?", pin="Mettre sur l’accueil", settings="Réglages", date="Date de départ", words="Les mots après le nombre",
               families={"Cadrans": "Cercle", "Épures": "Épure", "Tableaux": "Horizon"}),
}


def demo(lang):
    """Invented counters, with dates chosen so that the pictures say the same thing every day."""
    today, fr = date.today(), lang == "fr"
    def ago(years=0, days=0):
        d = today - timedelta(days=days)
        return d.replace(year=d.year - years, day=min(d.day, 28) if d.month == 2 else d.day)
    def counter(id, style, colors, kind, day, words, begun=None, **more):
        first = date(1970, 1, 1)
        return dict(id=id, style=style, colors=colors, kind=kind, day=(day - first).days, words=words[fr], **({"from": (begun - first).days} if begun else {}), **more)
    tomorrow = today + timedelta(days=1)
    return [
        counter("wedding", "HALO", 3, "MILESTONE", tomorrow.replace(year=tomorrow.year - 20), ("of marriage", "de mariage")),
        counter("house", "MOSAIC", 1, "SINCE", ago(years=8, days=290), ("in this house", "dans cette maison"), writing="ROUNDED"),
        counter("christmas", "TIDE", 0, "UNTIL", date(2020, 12, 25), ("Christmas", "Noël"), yearly=True),
        counter("smoking", "CIRCLE", 0, "SINCE", ago(days=212), ("without smoking", "sans fumer")),
        counter("cat", "MOON", 3, "SINCE", ago(years=3, days=215), ("with Olive the cat", "avec Olive le chat"), writing="FULL"),
        counter("holidays", "HORIZON", 0, "UNTIL", today + timedelta(days=47), ("the holidays", "les vacances"), begun=ago(days=120)),
        counter("guitar", "BLOOM", 0, "SINCE", ago(years=1, days=340), ("of guitar", "de guitare"), writing="ROUNDED"),
        counter("marathon", "RING", 0, "UNTIL", today + timedelta(days=12), ("the marathon", "le marathon"), begun=ago(days=48)),
        counter("concert", "RADAR", 0, "UNTIL", today + timedelta(days=26), ("the concert", "le concert"), begun=ago(days=40)),
        counter("summer", "ORBIT", 1, "UNTIL", date(2020, 6, 21), ("summer", "l’été"), yearly=True),
        counter("running", "WAVE", 2, "MILESTONE", ago(days=959), ("of running", "de course à pied"), step="DAYS_1000"),
    ]


# The home screen has 4 × 5 cells. For each widget: its page, its column, its row, its width and its height.
PLACES = {
    "holidays": (1, 0, 0, 4, 2),
    "wedding": (1, 0, 2, 2, 2), "smoking": (1, 2, 2, 2, 2),
    "christmas": (1, 0, 4, 2, 1), "marathon": (1, 2, 4, 1, 1), "guitar": (1, 3, 4, 1, 1),
    "house": (2, 0, 0, 2, 2), "cat": (2, 2, 0, 2, 2),
    "concert": (2, 0, 2, 2, 2), "summer": (2, 2, 2, 2, 2),
    "running": (2, 0, 4, 4, 1),
}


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
        found = list(ET.fromstring(raw[raw.index("<?xml"):]).iter("node"))
    except (ValueError, ET.ParseError):
        return []
    # A busy emulator complains that its own home screen "isn't responding", in front of everything else.
    if any("isn't responding" in n.get("text", "") for n in found):
        for n in found:
            if n.get("text") == "Wait":
                tap(centre(n))
        return []
    return found


def centre(node):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(label):
    """Centre of the first element with this text or description, or None."""
    for n in nodes():
        if plain(label).lower() in (plain(n.get("text")).lower(), plain(n.get("content-desc")).lower()):
            return centre(n)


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
    """All that a screen reader would say, as one line. A widget is a picture with a description."""
    return plain(" ".join(n.get(k) or "" for n in nodes() for k in ("text", "content-desc")))


def wait_text(text, timeout=30):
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
    # On the status bar, where the app has nothing: after a touch, no button has the grey of the one that a keyboard would press.
    tap((400, 20))


def home():
    """The first press leaves the app, the second one goes to the first page."""
    for _ in range(2):
        shell("input keyevent KEYCODE_HOME")
        time.sleep(1.5)


def turn():
    """The next page of the home screen."""
    w, h = screen().size
    shell(f"input swipe {int(w * .85)} {h // 2} {int(w * .15)} {h // 2} 200")
    time.sleep(1.5)


def widgets_page(text):
    """The page of the home screen with this widget: the launcher adds one when the others are full."""
    home()
    for _ in range(4):
        if text in on_screen():
            return
        turn()
    raise TimeoutError(f"“{text}” is not on the home screen, which says: {on_screen()}")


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
    wait_text(TEXTS[lang]["wedding"])
    save(lang, "editor")


def arrange():
    """Gives the widgets their places and their sizes. The launcher keeps them in a database, and reads it when it starts."""
    base = f"sqlite3 /data/data/{LAUNCHER}/databases/launcher_4_by_5.db"
    shown = re.findall(r'name="(\d+)">(\w+)<', shell(f"run-as {APP} cat shared_prefs/widgets.xml"))
    # It only writes the new widgets down once it is back on the screen, and forgets the others when it stops.
    home()
    end = time.time() + 30
    while int(shell(f"{base} 'select count(*) from favorites where appWidgetId > 0'")) < len(shown):
        if time.time() > end:
            raise TimeoutError("The launcher did not write all the widgets down")
        time.sleep(1)
    shell(base + ' "' + "".join("update favorites set screen={},cellX={},cellY={},spanX={},spanY={} where appWidgetId={};".format(*PLACES[c], id) for id, c in shown) + '"')
    shell(f"am force-stop {LAUNCHER}")
    home()
    time.sleep(6)
    settled(30)


def widgets(lang):
    """Places the widgets with the button of the app."""
    counters = demo(lang)
    fill(lang, counters)
    start()
    wait(TEXTS[lang]["wedding"])
    for c in counters:
        if c["id"] in placed:
            continue
        start(c["id"])
        tap(wait(TEXTS[lang]["pin"]))
        add = wait("Add to home screen")
        if not placed:
            look("pin")
        tap(add)
        placed.add(c["id"])
        time.sleep(3)
    arrange()
    widgets_page(TEXTS[lang]["wedding"])
    save(lang, "home")
    widgets_page(TEXTS[lang]["last"])
    save(lang, "more")


def setup(lang):
    """A widget from the list of the launcher opens the app, which asks what to show. Here, the last widget changes its counter."""
    fill(lang, demo(lang))
    last = max(int(i) for i in re.findall(rf"id=(\d+)\n.*host.*\n.*provider.*{re.escape(APP)}", shell("dumpsys appwidget")))
    shell(f"am start -W -n {APP}/.SetupActivity --ei appWidgetId {last}")
    at = wait(TEXTS[lang]["wedding"])
    look("choose")
    tap(at)
    time.sleep(2)
    widgets_page(TEXTS[lang]["wedding"])
    turn()
    if TEXTS[lang]["wedding"] not in on_screen():
        raise RuntimeError(f"The last widget did not change: {on_screen()}")


def language(lang):
    """The widgets change their words with the language of the app."""
    for other in ("en" if lang == "fr" else "fr", lang):
        fill(other, demo(other))
        start()
        wait(TEXTS[other]["wedding"])
        widgets_page(TEXTS[other]["wedding"])


def midnight(lang):
    """The day changes while the phone shows its home screen: the widget must follow by itself."""
    shell("settings put global auto_time 0")
    widgets_page(TEXTS[lang]["wedding"])
    shell(f"date {date.today():%m%d}2359{date.today():%Y}.40")
    time.sleep(8)
    wait_text(TEXTS[lang]["wedding"], 5)
    began = time.time()
    wait_text(TEXTS[lang]["late"], 240)
    print(f"The widgets changed {time.time() - began:.0f} s after 23:59:50", flush=True)


def look(name):
    """A picture that is not published, only there to be looked at."""
    settled(8).save(DEBUG / f"{name}.png")


def lying():
    """Waits until the app has turned with the phone. To look for a text before that would put the phone back upright."""
    end = time.time() + 30
    while screen().width < screen().height:
        if time.time() > end:
            raise TimeoutError("The app does not turn with the phone")
        shell("settings put system accelerometer_rotation 0; settings put system user_rotation 1")
        time.sleep(1)


def corners(lang):
    """What the published pictures do not show."""
    texts = TEXTS[lang]
    fill(lang, demo(lang))
    start("wedding")
    tap(wait(texts["date"]))
    time.sleep(1)
    look("calendar")
    shell("input keyevent KEYCODE_BACK")
    tap(wait(texts["words"]))
    time.sleep(2)
    look("keyboard")
    start("wedding")
    for family, style in texts["families"].items():
        tap(wait(family))
        wait(style)
        look(f"family-{family}")
    start()
    tap(wait(texts["settings"]))
    look("settings")
    for name, on, off in (
        ("dark", "cmd uimode night yes", "cmd uimode night no"),
        ("big", "settings put system font_scale 1.3", "settings put system font_scale 1.0"),
        ("side", "settings put system user_rotation 1", "settings put system user_rotation 0"),
    ):
        shell(on)
        time.sleep(2)
        try:
            for picture, counter in (("editor", "wedding"), ("board", None)):
                start(counter)
                if name == "side":
                    lying()
                wait_text(texts["wedding"])
                look(f"{picture}-{name}")
            # The home screen of a phone stays upright.
            if name != "side":
                widgets_page(texts["wedding"])
                look(f"home-{name}")
        finally:
            shell(off)
            time.sleep(2)
    # The three families must stay in sight on a narrow phone with big letters.
    shell("wm size 945x2100; settings put system font_scale 1.3")
    time.sleep(5)
    try:
        start("wedding")
        wait_text(texts["wedding"])
        look("editor-narrow")
    finally:
        shell("wm size reset; settings put system font_scale 1.0")
        time.sleep(5)


def sideways(lang):
    """On its side, a phone has little room: the calendar scrolls, and the keyboard must not change the style of the counter."""
    fill(lang, demo(lang))
    try:
        # The places of the date and of the words on this screen: to look for them would put the phone back upright.
        for name, at in (("calendar-side", (1740, 380)), ("keyboard-side", (1740, 570))):
            start("wedding")
            lying()
            settled(8)
            tap(at)
            time.sleep(3)
            look(name)
        shell("input keyevent KEYCODE_BACK")
        time.sleep(2)
        look("keyboard-closed")
        wait("Halo")
    finally:
        shell("settings put system user_rotation 0")
        time.sleep(2)


def cells(lang):
    """Small widgets, on a screen with very low cells, then with very narrow ones."""
    for name, change in (("low", "density 700"), ("narrow", "size 560x2400")):
        shell(f"wm {change}")
        time.sleep(6)
        try:
            home()
            turn()
            look(name)
        finally:
            shell(f"wm {change.split()[0]} reset")
            time.sleep(4)


def shipped(lang):
    """The APK that people download, on a phone that does not know the app."""
    adb("uninstall", APP, check=False)
    adb("install", shipped_apk)
    start()
    wait(TEXTS[lang]["empty"])
    look("shipped")


def prepare(apk):
    # To change the clock, and the places of the widgets.
    adb("root")
    time.sleep(3)
    adb("wait-for-device")
    adb("install", "-r", "-g", apk)
    for s in ("global hide_error_dialogs 1", "secure immersive_mode_confirmations confirmed", "global window_animation_scale 0", "global transition_animation_scale 0",
              "global animator_duration_scale 0", "global sysui_demo_allowed 1"):
        shell(f"settings put {s}")
    # The home screen has a lot to do just after the start, and again when the wallpaper changes.
    home()
    settled(30)
    shell(f"am broadcast --include-stopped-packages -n {APP}/.DemoWallpaper")
    time.sleep(5)
    settled(30)


def tidy():
    """A tidy status bar: same time, full battery, no notification. Android sometimes forgets it on the way."""
    for c in ("enter", "clock -e hhmm 1000", "battery -e level 100 -e plugged false", "network -e mobile hide",
              "notifications -e visible false"):
        shell(f"am broadcast -a com.android.systemui.demo -e command {c}")


if __name__ == "__main__":
    for d in (OUT, DEBUG):
        d.mkdir(exist_ok=True)
    debug_apk, shipped_apk, part = sys.argv[1:]
    prepare(debug_apk)
    placed, failed = set(), []
    if part == "checks":
        scenes = [(s, "fr") for s in (widgets, setup, language, corners, sideways, cells, midnight)] + [(shipped, "en")]
    else:
        scenes = [(s, part) for s in (empty, board, editor, widgets)]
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
    if failed:
        sys.exit("Failed: " + ", ".join(failed))
