# Changelog

Every version of Dot Notification, newest first. The app shows the same history under
**About › What's new**.

When you release a version, add it at the top. Never remove older entries.

---

## 1.2 · 17 December 2026

**Lights up while the phone sleeps**
- Fixed: the light didn't come on while the screen was off. Android and OxygenOS block apps from
  opening a screen in the background. The app now opens the black light page through a silent
  full-screen notification, the way alarm apps do.
- One tap on the black screen goes straight to the lock screen. *Tap to peek* is now off by
  default and can be turned on from the Light tab.

**Checks and feel**
- "Is everything working?" has a new **Screen-off light** line. It warns you when notifications,
  the Screen-off light notification type or full-screen notifications are blocked, and has a
  button to fix it.
- The welcome tour asks for notification permission at the end, which the screen-off light needs.
- Firmer haptics, with a **Light / Medium / Strong** choice inside the Haptics card on the Theme
  screen. The choice slides into view when you turn haptics on.

**Other**
- The What's new screen keeps every version's changes, so you can see how far the app has come.
- The README covers the notification permission and adds a troubleshooting entry for it.

## 1.1 · 16 December 2026

**Languages**
- Hindi, then Bengali, Marathi, Telugu, Tamil, Gujarati, Kannada, Malayalam, Spanish, French and
  Russian, with a grouped language picker. The language switches instantly, without the screen
  going dark.
- App names in the list stay in the phone's own language.
- "Made with love" lines stay in English in every language.

**Getting started**
- A theme step in the welcome tour, and the app always opens in the theme you chose, splash
  screen included.
- New dot defaults: 8 dp, 30 dp right of centre, in the middle of the status bar's height.
- 12 new loading tips for newer features.

**Sharing and polish**
- Share sends the app's install file along with the message.
- Accessibility pass for screen readers and larger text.
- The What's new screen, shown once after an update.
- New app ID: `com.nikhilvarun.dotnotification`.
- README with screenshots and an install guide.

## 1.0 · Where it began

- A coloured light for each app, as a dot or a ring around the camera.
- Shows on screen while you use the phone, and on a black page while the screen is off.
- Themes, quiet hours, a charging light, sky effects, a Quick Settings tile and the
  "Is everything working?" check screen.
