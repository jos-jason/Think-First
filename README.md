<div align="center">

<img src="docs/breath.svg" width="200" alt="Turquoise layers opening and closing like a breath">

# Think First

**A slow breath between the urge to open an app and opening it.**

[![Build](https://github.com/jos-jason/Think-First/actions/workflows/build.yml/badge.svg)](https://github.com/jos-jason/Think-First/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-2CC9C0)](LICENSE)
[![Download](https://img.shields.io/github/v/release/jos-jason/Think-First?label=download&color=2CC9C0)](https://github.com/jos-jason/Think-First/releases/latest)
![Android 12+](https://img.shields.io/badge/Android-12%2B-2CC9C0)
![No internet permission](https://img.shields.io/badge/internet%20permission-none-2CC9C0)

<br>

<img src="docs/breath.png" width="30%" alt="The pause: turquoise circles on white, with the words Breathe out">
&nbsp;&nbsp;
<img src="docs/check-in.png" width="30%" alt="The check-in: How do you feel right now? Then leave, or stay for 5, 7 or 10 minutes">
&nbsp;&nbsp;
<img src="docs/settings.png" width="30%" alt="Settings: breaths, usual minutes and the apps to pause before">

</div>

## What it does

Pick the apps you tend to open without thinking. When you open one:

1. **Breathe.** A calm white screen opens and closes with a slow breath.
2. **Notice.** *How do you feel right now?* Bored, anxious, tired, lonely, or not sure.
3. **Choose.** Leave, or stay for a few minutes. When they're up, the pause comes back.

It's a pause, not a wall. You can always go on, and every setting changes at once. No streaks, no scores, no scolding.

## Make it yours

- **Breaths:** one to six, ten seconds each.
- **Minutes:** choose which stays you're offered, including your own numbers.
- **Per app:** give an app its own minutes, or let it use your usual ones.
- **What you've noticed:** see which feelings came up over the last 7 days, and how often you left.

## Private by design

- No internet permission, no accounts, no analytics and no cloud backup.
- Check-ins stay on your phone, and you can erase them at any time.
- It uses Android's accessibility access to hear *which app* came to the front. It is declared without permission to read window content, so it can't see your screen or what you type. See [`watch_service.xml`](app/src/main/res/xml/watch_service.xml).

## Install

1. On your phone, download **Think-First.apk** from the [latest release](https://github.com/jos-jason/Think-First/releases/latest) and open it. Android may ask you to allow installs from your browser.
2. Open Think First and tap **Open accessibility settings**.
3. Turn Think First on. If Android calls it a restricted setting, open App info, tap the three dots, choose **Allow restricted settings**, and try again.
4. Under **Pause before**, choose your apps.

It needs Android 12 or later. Think First can't go online, so it can't tell you about updates; check the releases page now and then.

## Good to know

- Your phone app, launcher, keyboard and Settings are never paused.
- The chosen app can flash up briefly before the pause covers it.
- It covers whole apps, not websites in a browser.
- Force-stopping Think First turns its accessibility access off. The main screen tells you when it's off.
- It's new. It has been tested on an Android 16 emulator, and is only just starting out on a real phone with GrapheneOS.

## How it's built

Kotlin and Jetpack Compose, in a handful of small files.

| File | Job |
|---|---|
| [`WatchService`](app/src/main/kotlin/dev/jj/thinkfirst/WatchService.kt) | Hears which app came to the front, and starts the pause |
| [`Gate`](app/src/main/kotlin/dev/jj/thinkfirst/Gate.kt) | Decides when a pause is due |
| [`PauseActivity`](app/src/main/kotlin/dev/jj/thinkfirst/PauseActivity.kt) | The breath, the check-in and the choice |
| [`MainActivity`](app/src/main/kotlin/dev/jj/thinkfirst/MainActivity.kt) | Settings, and what you've noticed |
| [`Store`](app/src/main/kotlin/dev/jj/thinkfirst/Store.kt) | Keeps settings and check-ins on the phone |

To build it yourself you need JDK 17, the Android SDK, and a phone with USB debugging on:

```bash
git clone https://github.com/jos-jason/Think-First.git
cd Think-First
./gradlew installDebug
```

Run the tests with `./gradlew testDebugUnitTest`.

## License

[MIT](LICENSE)
