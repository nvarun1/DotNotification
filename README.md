# Dot Notification

**The notification light your phone forgot to include.**

Phones used to have a small LED that blinked when a message came in. You could tell at a glance, from across the room, that something was waiting for you. Most phones today have quietly dropped it.

Dot Notification brings it back. When a notification arrives, a small glowing dot lights up near the top of your screen, or a ring glows around your front camera. Each app glows in its own colour, so you know whether it's WhatsApp, Gmail or your work chat before you even pick up the phone. It keeps glowing with the screen off too, until you've seen it.

<p align="center">
  <img src="docs/screenshots/apps.jpg" width="260" alt="The Apps screen with the glowing apps and live preview">
  &nbsp;
  <img src="docs/screenshots/app-light.jpg" width="260" alt="Choosing how Instagram's light glows">
  &nbsp;
  <img src="docs/screenshots/theme-cards.jpg" width="260" alt="Choosing a theme">
</p>

---

## Contents

- [What it does](#what-it-does)
- [Screenshots](#screenshots)
- [Requirements](#requirements)
- [Installing the app](#installing-the-app)
- [First-time setup](#first-time-setup)
- [If the light stops working](#if-the-light-stops-working)
- [Updating and uninstalling](#updating-and-uninstalling)
- [Permissions, and why each one is needed](#permissions-and-why-each-one-is-needed)
- [Privacy](#privacy)
- [Languages](#languages)
- [Building from source](#building-from-source)
- [Project status](#project-status)
- [Feedback](#feedback)
- [Credits](#credits)
- [Licence](#licence)
- [About the author](#about-the-author)

---

## What it does

**The light itself**
- **A colour for every app.** Match each app's logo colour automatically, pick one from the palette, or mix any colour you like.
- **Dot or camera ring.** A small dot beside the camera, or a glowing ring around the punch-hole camera itself.
- **Blink patterns.** Pulse, Steady, Double blink or Heartbeat, so you can tell apps apart even without seeing the colour.
- **Priority apps.** When several apps are waiting, the ones that matter most show first.
- **Works with the screen off.** A black page with only the dot lit. On OLED screens the black pixels stay off, so it costs very little battery.
- **Your size and spot.** Out of the box it's an 8 dp dot, 30 dp right of the middle, halfway down the status bar. You can move and resize it, and preview the result straight away.

**Living with it**
- **Quiet hours.** The screen stays dark at night. Anything you missed lights up when quiet hours end.
- **Pocket and face-down.** The screen stays dark while the phone is in a pocket or bag, or face down on a table.
- **Charging light.** A green glow while charging that stays steady once the battery is full, like a classic LED.
- **Low battery light.** A red double blink when the battery is running low.
- **Screen care.** The dot slowly circles its spot and can swap sides on a timer, so no single group of pixels is lit for too long.
- **Quick Settings tile.** Turn the light on or off from the notification shade.

**Making it yours**
- **Pick your look on day one.** The welcome tour asks you to choose a theme, and the app opens in it every time until you change it.
- **18 built-in themes** plus Material You (colours from your wallpaper), and a theme maker for building your own.
- **Sky effects.** Rain, snow, auroras and shooting stars drawn softly behind the app. They can follow the seasons or the live weather.
- **Festival skies.** Diwali, Holi, Navratri, Eid and Christmas light up the app on their days.
- **12 languages,** including 8 Indian languages.

**Peace of mind**
- **"Is everything working?"** A built-in check that finds what's stopping the light and shows you how to fix it, with steps for your phone's brand.
- **Backup and restore.** Save all your colours and settings to a file and restore them on a new phone.
- **Share.** Send the app to a friend straight from the About screen.

---

## Screenshots

### Welcome tour

| Welcome | A colour for every app | Pick your look | Privacy |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/welcome.jpg" width="190" alt="Welcome screen"> | <img src="docs/screenshots/colour-for-every-app.jpg" width="190" alt="A colour for every app"> | <img src="docs/screenshots/pick-your-look.jpg" width="190" alt="Pick your look"> | <img src="docs/screenshots/privacy.jpg" width="190" alt="Your notifications stay private"> |

### Everyday use

| Apps | One app's light | Light tab | Light options |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/apps.jpg" width="190" alt="Apps screen"> | <img src="docs/screenshots/app-light.jpg" width="190" alt="Choosing an app's light"> | <img src="docs/screenshots/light-tab.jpg" width="190" alt="Light tab"> | <img src="docs/screenshots/light-options.jpg" width="190" alt="More light options"> |

### Themes, checks and About

| Sky effects | Themes | Is everything working? | About |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/theme-sky-effects.jpg" width="190" alt="Sky effects and festival skies"> | <img src="docs/screenshots/theme-cards.jpg" width="190" alt="Theme cards"> | <img src="docs/screenshots/is-everything-working.jpg" width="190" alt="Is everything working"> | <img src="docs/screenshots/about.jpg" width="190" alt="About screen"> |

---

## Requirements

- An Android phone running **Android 8.0 (Oreo) or newer**.
- Works best on phones with an **OLED (AMOLED) screen**, where the black screen-off page uses almost no power. On LCD screens it still works, but the backlight stays on while the light shows.
- The camera ring needs a **punch-hole front camera**. On other phones the app offers the dot only.
- About 10 MB of free space.

---

## Installing the app

Dot Notification isn't on the Google Play Store yet, so for now it's installed from its APK file (Android's install file). There are two ways to get it.

### Option 1: Download it from GitHub

1. Open the **[Releases](../../releases)** page of this repository.
2. Under the latest version, tap **`DotNotification-<version>.apk`** to download it.
3. When the download finishes, tap **Open**, or find the file in your **Files** or **Downloads** app.
4. Android will ask you to allow installs from your browser. Tap **Settings**, turn on **Allow from this source**, then go back.
5. Tap **Install**.
6. If Google Play Protect warns that it doesn't recognise the app, tap **More details › Install anyway**. This warning appears for any app that doesn't come from the Play Store. It doesn't mean anything is wrong with the app.
7. Tap **Open**, then follow the [first-time setup](#first-time-setup).

### Option 2: Install an APK someone shared with you

If a friend sent you the app from **About › Share Dot Notification**, you'll receive a file called `DotNotification-<version>.apk` on WhatsApp, Telegram, Quick Share (Nearby Share), Bluetooth or email.

1. Tap the file in the chat to download it, then tap it again to open it.
   - On **WhatsApp**, the text message that comes with the app is sometimes dropped. Only the file arrives, and that's fine.
2. Android will ask you to allow installs from that app (for example WhatsApp or Files). Tap **Settings**, turn on **Allow from this source**, then go back.
3. Tap **Install**. If Play Protect shows a warning, tap **More details › Install anyway**.
4. Tap **Open**, then follow the [first-time setup](#first-time-setup).

> **Tip:** once it's installed, you can turn "Allow from this source" back off for that app. Dot Notification keeps working.

> **Only install the APK from this page or from someone you trust.** An APK from an unknown website could be a modified copy.

---

## First-time setup

The first time you open the app, a short welcome tour walks you through everything:

1. **What the app does.** Two quick pages.
2. **Pick your look.** Choose a theme. You can change it any time later from the Theme screen.
3. **Your privacy.** What the app can and can't see.
4. **Two quick permissions** (and, the first time you test the light, Android also asks to let the app **show notifications**, which the screen-off light needs):
   - **Notification access**, so the app knows when a notification arrives.
   - **Display over other apps**, so it can draw the dot on your screen.

Then give a few apps a colour. Tap any app in the list, choose its colour and blink pattern, and tap **Save**.

### "Restricted setting" on Android 13 and newer

When an app is installed from a file instead of the Play Store, Android 13 and later sometimes greys out **Notification access** and shows **"Restricted setting"**. This is a normal Android safety step, and it's easy to get past:

1. Open **Settings › Apps › Dot Notification**.
2. Tap the **⋮** menu in the top-right corner, then **Allow restricted settings**, and confirm.
3. Go back to Dot Notification and allow **Notification access** again.

### Let it run in the background

Many phones (OnePlus, Xiaomi, Samsung, Oppo, Vivo, Realme and others) stop apps in the background to save battery, and that can quietly stop the light. In the app, open the **Light** tab and tap **Is everything working?**. It checks everything and shows the exact steps for your phone's brand. Usually that means:

- **Battery** set to **Unrestricted** (or "Don't optimise").
- **Auto launch / Autostart** allowed, if your phone has that setting.
- On some phones, **locking the app in Recent apps** so it isn't cleared.

---

## If the light stops working

Open **Light › Is everything working?** first. It covers most problems. If you'd rather check by hand:

| What you see | What to try |
|---|---|
| No light at all | Check the main switch at the top of the app is on, and that the app has a colour. |
| The light works for a while, then stops | Set battery to **Unrestricted** and allow **Auto launch**. Your phone is closing the app in the background. |
| Notification access is greyed out | See ["Restricted setting"](#restricted-setting-on-android-13-and-newer) above. |
| No light while the screen is off | Allow Dot Notification to **show notifications** (Settings › Apps › Dot Notification › Notifications), and keep its **Screen-off light** notification category turned on. On Android 14+, also check **Settings › Apps › Special app access › Full screen notifications**. |
| The test light doesn't appear | Allow Dot Notification to **show notifications** when asked. It needs this to send itself the test. |
| Nothing at night | Check **Quiet hours** on the Light tab. |
| Nothing in my pocket | That's **Pocket and face-down** at work. It lights up again once you take the phone out. |
| It stopped after a phone update | Updates sometimes reset battery settings. Run **Is everything working?** again. |

---

## Updating and uninstalling

**Updating.** Download or receive the newer APK and install it the same way. It installs over the old version and keeps all your colours and settings.

**If you installed a very early test version,** Android may refuse the update or install it as a second app. In that case:
1. In the old app, go to **About › Back up to a file**.
2. Uninstall the old app.
3. Install the new APK, then go to **About › Restore from a file** and pick your backup.

**Moving to a new phone.** Use **About › Back up to a file** (or **Back up and share**) on the old phone, then **Restore from a file** on the new one.

**Uninstalling.** Long-press the app icon and choose **Uninstall**, or go to **Settings › Apps › Dot Notification › Uninstall**. Everything the app stored is removed with it.

---

## Permissions, and why each one is needed

| Permission | Why the app needs it | Required? |
|---|---|---|
| Notification access | To know *that* a notification arrived and which app sent it. | Yes |
| Display over other apps | To draw the dot on top of whatever you're using. | Yes |
| Ignore battery optimisation | So Android doesn't stop the light in the background. | Strongly recommended |
| Show notifications | To light up while the screen is off: Android opens the black light page through a silent notification, as alarm apps do. Also used for the test light. | Yes, for the screen-off light |
| Full-screen notifications | Lets that silent notification open the light page over the lock screen. Allowed automatically on most phones. | Yes, for the screen-off light |
| Approximate location | Only for the **Live weather** sky effect, if you turn it on. | Optional |
| Internet | Only to fetch the live weather, if you turn it on. | Optional |

---

## Privacy

In short: **your notifications stay on your phone.**

- **It never reads your messages.** The app only notes which app a notification came from, never its title, its text or who sent it.
- **Nothing leaves your phone.** Which apps notify you, your colours and your settings are stored on the phone only, and they're removed when you uninstall.
- **The internet is used for live weather only, and only if you turn it on.** Then, your approximate area (rounded to about 10 km) is sent to [Open-Meteo](https://open-meteo.com) to get the forecast. Nothing about your notifications or apps is ever sent.
- **No ads, no tracking, no account.** There's nothing to sign up for, and nothing is collected about you.

The full privacy policy is inside the app, under **ⓘ About**.

---

## Languages

Dot Notification follows your phone's language. You can also pick one yourself under **About › Language**.

- **English**
- **Indian languages:** हिन्दी (Hindi), বাংলা (Bengali), मराठी (Marathi), తెలుగు (Telugu), தமிழ் (Tamil), ગુજરાતી (Gujarati), ಕನ್ನಡ (Kannada), മലയാളം (Malayalam)
- **Other languages:** Español (Spanish), Français (French), Русский (Russian)

The translations are new. If something reads oddly in your language, please let me know through **About › Send feedback**.

---

## Building from source

**You'll need**
- [Android Studio](https://developer.android.com/studio) (recent version)
- JDK 21 (bundled with Android Studio)
- Android SDK 37

**Steps**
```bash
git clone https://github.com/nvarun1/DotNotification.git
cd DotNotification
./gradlew assembleDebug
```
The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To install it on a phone connected with USB debugging:
```bash
./gradlew installDebug
```
Or just open the folder in Android Studio and press **Run**.

**Built with:** Kotlin, Jetpack Compose and Material 3. Minimum Android 8.0 (API 26), target API 37.

**Where things live**
```
app/src/main/java/com/nikhilvarun/dotnotification/
├── led/    the light itself: notification listener, dot drawing, screen-off page,
│           camera ring, quiet hours, pocket detection, Quick Settings tile
├── data/   settings, backup, colours, languages, festivals, seasons and weather
└── ui/     every screen: welcome, apps, light, themes, checks, about
app/src/main/res/values-*/   translations (one folder per language)
docs/screenshots/            the images in this README
```

---

## Project status

- **Version:** 1.2. See [CHANGELOG.md](CHANGELOG.md) for what changed in every version.
- **Google Play:** not yet. It's being prepared for release. Until then, install it from [Releases](../../releases) or from a shared APK.
- **Tested on:** OnePlus Nord 5 (Android 16). It's built to work on any Android 8.0+ phone. Brand-specific battery help is included for the most common makers.

---

## Feedback

Found a bug, or have an idea? I'd love to hear it.

- In the app: **About › Send feedback**. Your app version and phone model are added automatically, which helps a lot.
- Or reach me on [LinkedIn](https://www.linkedin.com/in/nikhil-kumar-varun/).

---

## Credits

- Weather data by [Open-Meteo.com](https://open-meteo.com) (used only for the optional Live weather sky).
- Phone-brand battery guidance draws on [Don't kill my app!](https://dontkillmyapp.com).
- Built with [Jetpack Compose](https://developer.android.com/jetpack/compose) and [AndroidX](https://developer.android.com/jetpack/androidx).

---

## Licence

Copyright © 2026 Nikhil Kumar Varun. **All rights reserved.**

The source code is shared for viewing only. Please don't copy, modify, redistribute or publish it, in whole or in part, without my written permission.

---

## About the author

<img src="docs/screenshots/about.jpg" width="220" align="right" alt="About screen with the author's details">

Hi, I'm **Nikhil Kumar Varun**. I designed and built Dot Notification because I genuinely missed the little notification LED on my old phones. What started as a small fix for myself grew into themes, skies, festival lights and twelve languages.

- **GitHub:** [@nvarun1](https://github.com/nvarun1)
- **LinkedIn:** [Nikhil Kumar Varun](https://www.linkedin.com/in/nikhil-kumar-varun/)

Made with ❤️ in India.

<br clear="right">
