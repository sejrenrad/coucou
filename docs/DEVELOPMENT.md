# Build it, test it, release it

**English** · [Français](fr/DEVELOPMENT.md) · [Back to the README](../README.md)

On every push to `main`, GitHub Actions ([`build.yml`](../.github/workflows/build.yml)) runs the tests, builds the APK, takes the screenshots, releases new versions and updates the website.

To do the same on your own machine, you need a JDK 17 or later and the Android SDK, with its path in `ANDROID_HOME` or in `local.properties` (`sdk.dir=…`). Gradle downloads the missing parts of the SDK if its licences have been accepted.

```sh
./gradlew :app:testDebugUnitTest    # tests
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

An APK built at home has the debug key: Android refuses to install it over the released one.

## Release it

The version is in `version.properties`. Raise both numbers and push to `main`: if the tests pass, GitHub signs the APK and publishes it under Releases. A version that is already released is left alone.

The workflow needs two repository secrets: `SIGNING_KEY` (`base64 -w0 signing/coucou.keystore`) and `SIGNING_KEY_PASSWORD` (the content of `signing/keystore.pass`). Without them, it only builds a test APK. Keep a copy of the `signing/` folder and never publish it: updates must be signed with the same key.

## The screenshots and the website

The screenshots are not in the repository. GitHub installs the app on three Android emulators at the same time. The first two, one for English and one for French, fill it with invented counters, put the widgets on the home screen and photograph the result. The third one checks that a widget can change its counter, that the widgets follow the language of the app, that they change at midnight, after moving the clock to 23:59, and that the APK to be released can be installed and opened. If a step fails, nothing is published, and the `screenshots-…` files of the run show what was on the screen.

- `tools/screenshots.py`: the demo counters, and one function per picture. After changing a button or a title in the app, change its name there too.
- `PicturesTest.kt`: draws every style at every size with the graphics code of Android, checks that the words can be read, and makes the pictures of the styles for the website and the READMEs. The `pictures` file of the run has them all, to be looked at after changing a drawing.
- `tools/site.sh`: puts the website together from `site/`, those pictures and the screenshots.
- `docs/icon.svg`: the icon, for the website and the READMEs. The app has the same drawing in `app/src/main/res/drawable/ic_launcher_*.xml`: change them together.

## What is where

The app is written in Kotlin with Jetpack Compose. A widget is a picture drawn by the app, and the app shows the same drawings instead of an imitation.

| In `app/src/main/java/app/coucou/` | |
|---|---|
| `Counter.kt` | what a counter is made of |
| `Reading.kt` | the calendar: what a counter says on a given day, without any words |
| `Words.kt` | the same thing as a sentence, in English or French |
| `CounterWidget.kt` | shows the widgets, places them, changes them at midnight |
| `Store.kt` | saves the counters, and which one each widget shows |
| `draw/Pen.kt` | what the styles have in common: colours, and texts that fit in their place |
| `draw/Style.kt` | the list of the styles, each in its own file next to it |
| `draw/Dial.kt`, `draw/Thin.kt` | what the round styles, and the ones without any background, have in common |
| `ui/` | the two screens: all the counters, and one counter |
