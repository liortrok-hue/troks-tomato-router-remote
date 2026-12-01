# linksysinfo.org — 1.0.0-RC3 update post

Where to post: as a **reply** in the existing Troks Tomato Router Remote thread
(Tomato Firmware → FreshTomato). If you'd rather open a new thread, the title is below.
Post it only once the version is live on Google Play.

The forum runs XenForo, so the body uses **BBCode**. In the editor, switch to BBCode mode
(the `[ ]` button in the toolbar) before pasting, or the tags will show up as text.

This is a small bug-fix release, so no screenshots are needed.

---

## Title (only for a new thread)

```
Troks Tomato Router Remote 1.0.0-RC3 – all LAN bridges on Tomato64
```

## Body (BBCode)

```
Hi everyone,

[B]Troks Tomato Router Remote 1.0.0-RC3[/B] is out – the free, open-source Android app for FreshTomato and Tomato64 routers. Nothing to install on the router: it talks to the router's own web interface.

[URL='https://play.google.com/store/apps/details?id=com.troks.tomatorouter.remote']Google Play[/URL] · [URL='https://github.com/liortrok-hue/troks-tomato-router-remote']Source on GitHub (GPLv3)[/URL]

This is the third release candidate before the official 1.0.0 (version code 16). It installs as a normal update and keeps your settings, profiles and saved passwords. It's a small bug-fix release:

[SIZE=5][B]Fixes[/B][/SIZE]

[LIST]
[*][B]Tomato64: all LAN bridges are shown.[/B] The app only read [FONT=courier new]br0[/FONT]–[FONT=courier new]br3[/FONT], so routers with more than four LAN bridges showed just the first four. Now every bridge (up to 16, [FONT=courier new]br0[/FONT]–[FONT=courier new]br15[/FONT]) appears on the Overview and in the DHCP ranges. Bridges that aren't in use are skipped
[*][B]CPU temperature graph reads as one line.[/B] The app records the temperature only while it's open, so after short visits the graph showed separate dots and short flat bars. Times the app was closed are now joined with a faint dashed line (with no fill, since nothing was measured there)
[/LIST]

Thanks for reporting the bridges bug here in the thread (8 bridges on Tomato64, only 4 showing in the app)! I don't have a Tomato64 router with more than four bridges to test on, so if you're running one, please let me know whether all of them show up now.

As this is a release candidate, bug reports are especially welcome – here or as an issue on GitHub!
```
