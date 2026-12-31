# Privacy policy

Effective 29 December 2026. Applies to the Nebula Launcher app
(`com.jwlei.nebula`), as released at
https://github.com/jwlei/nebula-launcher. Nebula is an independent fork of
[Supernova](https://github.com/tanujnotes/Supernova); this policy covers
Nebula only.

## In short

Nebula collects no data. It has no internet permission, no analytics, no
ads, no accounts and no tracking. Everything it reads stays on your phone,
and nothing is sent to the developer or anyone else.

## What Nebula reads locally

Each of these is used only on the device, only for the feature named, and
most are off until you turn the feature on.

| Access | Used for | When it is asked for |
| --- | --- | --- |
| Installed apps (`QUERY_ALL_PACKAGES`) | Showing your apps in the drawer, on the home screen and in search, the App screens picker, which app opens a web address you type in search, and when an app was installed or last updated, for the New/Updated tab in search and to find newly installed apps for the drawer | Granted at install; a launcher needs it to work |
| Contacts (`READ_CONTACTS`) | Contacts in search results, with what your other apps have added to them (a chat or a call in a messaging app), and the feed's contacts card, and a contact you place on the home screen from search, whose name, picture and link are then kept in your layout and its backups | Only when you turn on contact search or that card |
| Calendar (`READ_CALENDAR`) | The feed's upcoming events card, and the Calendar and At a glance widgets | Only when you add that card, tap the Calendar widget to show your events, or switch on events for At a glance |
| Notification access | Notification badges, notifications in an app's long-press menu, the feed's media card, and what is playing in the Media player and At a glance widgets; the Media player remembers which app played last, to resume it | Only when you turn on one of these |
| Usage access (`PACKAGE_USAGE_STATS`) | The Screen time widget's count of today's time in each app. It is counted again each time the widget is drawn and never saved | Only if you add that widget and switch the access on in Android's settings |
| Photos you pick | The Photo frame widget. Android's photo picker hands Nebula only the pictures you pick; Nebula has no access to your gallery | Only when you choose photos for that widget |
| Accessibility service | Locking the screen, opening Recent apps and Quick settings from a gesture, the Home button or another app that asks Nebula to, taking a screenshot and opening the power menu from a gesture, and, if you pick it as the Capture method, taking a picture of your wallpaper for blur (below). It reads no screen content and nothing you type | Only after you agree in Nebula's dialog and switch it on in Android's settings |
| Screen capture (`FOREGROUND_SERVICE_MEDIA_PROJECTION`) | Taking one picture of your wallpaper for blur, without the accessibility service (below). It stops once the picture is taken, and after 15 seconds at most | Android asks you each time: when you ask for the picture, and once on your home screen after you change your wallpaper while blur is on |
| Device admin (force lock only) | Locking the screen from a gesture, as an alternative to the accessibility service. It can't wipe data or change passwords | Only if you choose this lock method |
| Root (`su`), on a rooted phone | Turning the screen off with the power key, as another way to lock it. Nebula runs one command to check that root is granted and one to press the power key, nothing else, and reads nothing with it | Only if you choose Root as the lock method; your root app then asks you |
| Phone (`CALL_PHONE`) | Direct dial shortcuts placed on the home screen | The first time you tap one |
| Post notifications | The "Test notification badge" row in Settings, and the notice that offers to update the blur after you change your wallpaper | Only when you tap that row, or once blur is on and Android asks you to allow notifications |
| Private space apps (`ACCESS_HIDDEN_PROFILES`) | Showing Android 15+ private space apps while Nebula is your home app | Granted at install |
| Fingerprint or face (`USE_BIOMETRIC`) | Opening Private apps, or the list that picks them, through Android's own unlock prompt. Nebula never sees your fingerprint, face or PIN, only whether the check passed | Only when you open Private apps or change which they are |
| Set alarms (`SET_ALARM`) | Handing a timer or alarm you type in search to your clock app | Granted at install; used only when you tap that result or press Enter on it |
| Clipboard | Copying a colour's hex code from the colour picker, and pasting one into it | Only when you tap Copy or Paste |
| Set wallpaper, close apps, request uninstall | Setting a wallpaper you picked, the optional Close app row, and uninstalling an app you chose | Granted at install; used only when you take that action |

### The wallpaper picture for blur

Android doesn't let a launcher read the wallpaper, so for blur behind the
dock, folders, menus, cards, search bars and the Background panel widget, Nebula
takes a screenshot: through Android's screen capture, which asks you each
time, or through its accessibility service, as you pick under Capture
method. It hides its own
screen for that moment, so the picture holds only your wallpaper, and paints
over the status and navigation bars. It is taken only when you ask for it
in Settings, tap the new-wallpaper notice or say yes to Android's question
after you change your wallpaper, and, with the accessibility
service, by itself while blur is on.
It is kept, shrunk, in Nebula's private app storage, used only to draw the
blur, and never shared or sent anywhere.

While blur is on for the long-press menu, Nebula also copies its own screen
(your icons, widgets or drawer) as the menu opens, to blur what is behind
it. That copy stays in memory, is never saved, and goes with the menu.

## What Nebula stores locally

Your layout, settings, icons, folders, drawer groups, Background panel widget
settings, your other widgets' settings, the shrunk copies of the photos you
picked for a Photo frame widget, your saved themes, recent colours from the colour picker, the icon packs you picked from last, the apps on the drawer's New tab and the install time of the newest app, the release whose What's new you have seen, the app that last played media, which gesture tips you have seen, your recent searches (only while Recent searches is on, which it is not until you turn it on), the wallpaper picture for
blur, a font file you picked, automatic backups and a crash log are kept in Nebula's private app
storage on your phone. Uninstalling Nebula, or clearing its storage,
deletes them. If you pick a folder under Copy automatic backups to a folder, Nebula also
copies its automatic backups there, and those copies stay when Nebula is
uninstalled.

## When something leaves your phone

Only when you do it yourself:

- **Web search.** Tapping a web search result opens your browser with your
  query on the search engine you picked. From then on that search engine's
  and that browser's privacy policies apply.
- **Search actions.** Tapping a web address you typed, or pressing Enter on
  it, opens it in your browser. A timer, alarm or event goes to your clock
  or calendar app, with what you typed for it.
- **Sharing.** Export backup and Share crash log hand a file to the app you
  choose. The crash log holds the error, the app version and the device
  model, and is sent only if you share it.
- **Report an issue** opens a new issue at
  https://github.com/jwlei/nebula-launcher/issues in your browser, with the
  app version, Android version and device model filled in. You can edit or
  remove these before posting.
- **Android backup.** If Android's own backup is on, it may back up your
  Nebula layout and settings or copy them to a new phone. Search history,
  app usage, automatic snapshots, the wallpaper picture and crash logs stay
  in local app storage.

## Children

Nebula is not aimed at children and collects no data from anyone.

## Changes

Changes to this policy are published in this file at
https://github.com/jwlei/nebula-launcher/blob/main/PRIVACY.md, with a new
effective date. Its history is public.

## Contact

Questions: open an issue at https://github.com/jwlei/nebula-launcher/issues.
