# linksysinfo.org — 1.0.0-RC update post

Where to post: as a **reply** in the existing Troks Tomato Router Remote thread
(Tomato Firmware → FreshTomato). If you'd rather open a new thread, the title is below.
Post it only once the version is live on Google Play.

The forum runs XenForo, so the body uses **BBCode**. In the editor, switch to BBCode mode
(the `[ ]` button in the toolbar) before pasting, or the tags will show up as text.

Screenshots (demo mode, no real IPs): use `08-login`, `01-overview` and `05-ip-traffic` from
`play-store/graphics/phone-screenshots/`. Attach with **Attach files → Insert → Full image** where
the `(image: …)` notes are, and delete the notes you don't use.

---

## Title (only for a new thread)

```
Troks Tomato Router Remote 1.0.0-RC – new login screen, redesigned bars, release candidate
```

## Body (BBCode)

```
Hi everyone,

[B]Troks Tomato Router Remote 1.0.0-RC[/B] is out – the free, open-source Android app for FreshTomato and Tomato64 routers. Nothing to install on the router: it talks to the router's own web interface.

[URL='https://play.google.com/store/apps/details?id=com.troks.tomatorouter.remote']Google Play[/URL] · [URL='https://github.com/liortrok-hue/troks-tomato-router-remote']Source on GitHub (GPLv3)[/URL]

[SIZE=5][B]Why 1.0.0-RC after 1.1.8?[/B][/SIZE]

The numbering goes back to [B]1.0.0[/B] in preparation for the official Google Play launch, and this is the release candidate for it. It is [B]newer[/B] than 1.1.8 (version code 13, up from 12), so it installs as a normal update and keeps your settings, profiles and saved passwords.

Here's what changed since 1.1.8:

[SIZE=5][B]New login screen[/B][/SIZE]

[LIST]
[*]Your profile is front and center: avatar, "Welcome back" and the router's address
[*]Connection details moved to a sheet with two tabs, [B]Home[/B] (local address) and [B]Away[/B] (external address), with a short explanation of what each one is for
[*]On a fresh install the screen simply asks you to add your first profile (or try the demo)
[/LIST]

(image: login screen)

[SIZE=5][B]Profiles[/B][/SIZE]

[LIST]
[*]New tile picker: tap to choose, pencil to edit, or add a new one
[*]Optional [B]default profile[/B]: the app always opens on it, and connects to it after fingerprint / face unlock
[*]A new profile is created only after you fill in its connection details and tap Save
[/LIST]

[SIZE=5][B]Redesigned top and bottom bars[/B][/SIZE]

[LIST]
[*]Top bar: profile name, router address and uptime together; tap the profile to switch
[*]Internet status shows a Wi-Fi mark that lights up step by step when online, crossed out when offline
[*]Bottom bar: a line that slides to the selected tab
[*]Smooth transitions when you connect and log out
[/LIST]

(image: overview)

[SIZE=5][B]Monitor and filters[/B][/SIZE]

[LIST]
[*][B]IP traffic[/B] now lists only devices that are online, A–Z (unnamed ones last, by IP). It refreshes every 30 seconds and on pull-down
[*]Framed filter chips with icons on Devices, Monitor and Tools
[*]« » marks show when a row scrolls sideways
[/LIST]

(image: IP traffic)

[SIZE=5][B]Fixes[/B][/SIZE]

[LIST]
[*]Edited connection details are saved as soon as you tap Save, not only after connecting
[/LIST]

As this is a release candidate, bug reports are especially welcome – here or as an issue on GitHub. Thanks to everyone who has tried the app and sent feedback so far!
```
