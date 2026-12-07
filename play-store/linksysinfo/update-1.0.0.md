# linksysinfo.org — 1.0.0 (official release) post

Where to post: as a **reply** in the existing Troks Tomato Router Remote thread
(Tomato Firmware → FreshTomato). For a launch you may prefer a new thread; the title is below.
Post it only once 1.0.0 is live on Google Play (production, not the closed test).

The forum runs XenForo, so the body uses **BBCode**. In the editor, switch to BBCode mode
(the `[ ]` button in the toolbar) before pasting, or the tags will show up as text.

The last post may have been RC2. If the RC3 post was never published, this one covers its two fixes too
(they are listed under "Fixes since RC2"). If RC3 *was* posted, you can delete that section.

Screenshots (demo mode, no real IPs): attach from `play-store/screenshots/phone/en-US/`
(`01-overview.png`, `02-devices.png`, `03-wifi.png`, `04-bandwidth.png`) with
**Attach files → Insert → Thumbnail** where the `(image: …)` note is, and delete the note.

---

## Title (only for a new thread)

```
Troks Tomato Router Remote 1.0.0 – Android app for FreshTomato & Tomato64, now on Google Play
```

## Body (BBCode)

```
Hi everyone,

[B]Troks Tomato Router Remote 1.0.0[/B] is out – the first official release of the free, open-source Android app for FreshTomato and Tomato64 routers. Nothing to install on the router: it talks to the router's own web interface.

[URL='https://play.google.com/store/apps/details?id=com.troks.tomatorouter.remote']Google Play[/URL] · [URL='https://github.com/liortrok-hue/troks-tomato-router-remote']Source on GitHub (GPLv3)[/URL]

After two weeks of closed testing, Google approved the app for production, so it's now open to everyone on Google Play – no tester sign-up needed. Version 1.0.0 (version code 23) installs as a normal update over the release candidates and keeps your settings, profiles and saved passwords.

A big thank-you to everyone in this thread who tested, reported bugs and suggested features. Much of what's in 1.0.0 came from you.

(image: 01-overview, 02-devices, 03-wifi, 04-bandwidth)

[SIZE=5][B]What the app does[/B][/SIZE]

[LIST]
[*][B]Profiles:[/B] up to 5 routers or users, each with a Home (local) and Away (external) address. The app tries the local one first and reconnects through the external one when you leave home. Fingerprint / face sign-in and a default profile
[*][B]Overview:[/B] model, firmware, uptime, CPU load, memory, WAN status, all LAN bridges, CPU temperature with a 1h / 24h graph, and a card per Wi-Fi radio
[*][B]Devices:[/B] who's connected, with band and signal. Filter, sort by name or IP, favorites, block internet access, static DHCP, Wake-on-LAN, ping
[*][B]Wi-Fi:[/B] turn bands on/off, change SSID and password, and a site survey of nearby networks drawn over the channels
[*][B]Monitor:[/B] live bandwidth per interface, live IP traffic per device, and 24h / daily / weekly / monthly history
[*][B]Manage:[/B] WAN connection, port forwarding, DMZ, static IPs, DDNS, admin access
[*][B]Tools:[/B] ping, traceroute and DNS lookup from the router, shell commands, the system log, and optional log alerts (Beta)
[*][B]Make it yours:[/B] light / dark theme, 31 color palettes or your wallpaper colors, text size, and English, Hebrew, Russian and Arabic
[*][B]Privacy:[/B] no account, no ads, no analytics. Passwords are encrypted on the phone, and the router's HTTPS certificate is pinned on first connect
[/LIST]

No router handy? Tap [I]Try demo mode[/I] on the login screen to look around with a simulated router.

[SIZE=5][B]Fixes since RC2[/B][/SIZE]

[LIST]
[*][B]Tomato64: all LAN bridges are shown.[/B] The app only read [FONT=courier new]br0[/FONT]–[FONT=courier new]br3[/FONT]. Now every bridge (up to 16) appears on the Overview and in the DHCP ranges
[*][B]CPU temperature graph reads as one line.[/B] Times the app was closed are joined with a faint dashed line instead of leaving separate dots
[/LIST]

Thanks again for reporting the bridges bug (8 bridges on Tomato64, only 4 showing)! I still don't have a Tomato64 router with more than four bridges, so if you run one, please confirm they all show up now.

Bug reports and ideas are always welcome – here or as an issue on GitHub. And if you like the app, a rating on Google Play helps other Tomato users find it!
```
