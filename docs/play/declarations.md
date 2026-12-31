# Play Console declarations

Text to paste into the Play Console's App content forms. Keep it in step with
`nebula_accessibility_disclosure` (the in-app dialog) and `PRIVACY.md`.

The store description for Play is `full_description.txt` here, not the one
under `fastlane/`: Play allows 4,000 characters and renders lists poorly, and
its listing leaves out the Nova Launcher sentence.

## Accessibility API

**Is the app an accessibility tool?** No (`isAccessibilityTool="false"`).

**Core functionality the API is used for:**

> Nebula is a home screen app. The accessibility service is optional and off
> by default. It is used for two features the user turns on:
>
> 1. Gestures the user binds to Lock screen, Recent apps, Quick settings,
>    Power menu or Take screenshot. These call `performGlobalAction`; Android
>    gives a home screen app no other way to do them. A screenshot from a
>    gesture is taken and saved by Android itself; the app never sees it.
> 2. Blur behind the dock, folders and menus. Android does not let a launcher
>    read the wallpaper, so with blur on, the launcher hides its own window
>    for a moment and calls `takeScreenshot` to get a picture of the
>    wallpaper alone. The picture is shrunk, blurred and kept in the app's
>    private storage, only to draw the blur. If any other window is in front
>    at that moment, no picture is taken.
>
> The service subscribes to no accessibility events, does not retrieve
> window content (`canRetrieveWindowContent="false"`) and performs no
> gestures. The app has no internet permission, so nothing it reads can
> leave the device.

**Prominent disclosure:** before the user is sent to Android's accessibility
settings, every entry point shows a dialog that states the uses above and
what is not read, with Agree and Decline (`PermissionPrompts.explainAccessibility`).

**Video:** record, on one phone, in one take:

1. Settings > Gestures, bind a swipe to Lock screen; the warning row appears.
2. Tap it: the disclosure dialog, then Agree.
3. Android's accessibility screen: turn Nebula on.
4. Back home: the swipe locks the screen.
5. Turn on blur in Theme: the screen blinks once and the dock blurs.

## Data safety

- Data collected: none. Data shared: none.
- Reason: the app has no internet permission; everything it reads stays on
  the device.
- Encryption in transit: not applicable (no data is transmitted).
- Deletion request: not applicable (no data leaves the device; uninstalling
  removes it).

## Other permissions

- **QUERY_ALL_PACKAGES:** the app is a launcher; it lists every installed
  app in its drawer, home screen and search. Launchers are a permitted use.
- **PACKAGE_USAGE_STATS:** only for the Screen time widget, which shows
  today's time per app. Counted when drawn, never stored.
- **Device admin (force lock only):** an alternative to the accessibility
  service for the Lock screen gesture. It cannot wipe data or change
  passwords.

## Ads and content rating

- Contains ads: no.
- Content rating questionnaire: a utility with no user-generated content,
  no communication between users and no purchases.

## Signing

Play Console has `com.jwlei.nebula` registered to the release key, whose
fingerprint is in `nebula/release-key.sha256`. Before the first open testing or
production release, on the Play app signing page, choose Change key and provide
a copy of that same key. With the key Google makes by default, a phone could
not update between the Play and GitHub builds.

The build signs an APK or a bundle with no other key: it stops instead.
