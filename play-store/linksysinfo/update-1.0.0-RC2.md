# linksysinfo.org — 1.0.0-RC2 update post

Where to post: as a **reply** in the existing Troks Tomato Router Remote thread
(Tomato Firmware → FreshTomato). If you'd rather open a new thread, the title is below.
Post it only once the version is live on Google Play.

The forum runs XenForo, so the body uses **BBCode**. In the editor, switch to BBCode mode
(the `[ ]` button in the toolbar) before pasting, or the tags will show up as text.

The last post on the forum was for 1.0.0-RC, so this one also covers RC1 (sorting, one-line speeds).

Screenshots (demo mode, no real IPs) are in `play-store/linksysinfo/images/`:
`rc2-wifi-nearby.png`, `rc2-overview-cpu.png`, `rc2-overview-wifi.png`. Attach with
**Attach files → Insert → Full image** where the `(image: …)` notes are, and delete the notes you don't use.

---

## Title (only for a new thread)

```
Troks Tomato Router Remote 1.0.0-RC2 – Wi-Fi site survey, CPU / radio temperatures, new palettes
```

## Body (BBCode)

```
Hi everyone,

[B]Troks Tomato Router Remote 1.0.0-RC2[/B] is out – the free, open-source Android app for FreshTomato and Tomato64 routers. Nothing to install on the router: it talks to the router's own web interface.

[URL='https://play.google.com/store/apps/details?id=com.troks.tomatorouter.remote']Google Play[/URL] · [URL='https://github.com/liortrok-hue/troks-tomato-router-remote']Source on GitHub (GPLv3)[/URL]

This is the second release candidate before the official 1.0.0 (version code 15). It installs as a normal update and keeps your settings, profiles and saved passwords. Here's what changed since 1.0.0-RC:

[SIZE=5][B]Nearby networks (Wi-Fi site survey)[/B][/SIZE]

The app's version of [I]Tools → Wireless Survey[/I], at the top of the Wi-Fi tab:

[LIST]
[*]Every network the router hears is drawn as a hill over the channels it occupies, as high as its signal. Your own networks are highlighted
[*]Tap a hill to highlight that network; switch between 2.4 and 5 GHz
[*]An arrow under the graph opens the full list: name, channel, width, security (open networks in red) and signal in dBm
[*]By default the app only reads the results the router already has, so nothing on your network changes. A new scan runs only when you tap ↻ and confirm, because the radios pause for a few seconds while scanning
[*]FreshTomato ([FONT=courier new]wl scanresults[/FONT]) and Tomato64 ([FONT=courier new]iw scan dump[/FONT])
[/LIST]

(image: rc2-wifi-nearby)

[SIZE=5][B]Wi-Fi tab[/B][/SIZE]

[LIST]
[*]Your networks now fold to a single line: name, band, on/off and number of devices, with the on/off switch. Tap the arrow for all the settings
[/LIST]

[SIZE=5][B]Overview: temperatures and radios[/B][/SIZE]

[LIST]
[*][B]CPU temperature[/B] next to the CPU load, with a graph for the last hour or 24 hours, hour marks on the axis and a bubble when you slide your finger over it. °C or °F, your choice
[*]The router doesn't keep temperature history, so the app records it while it's open (once a minute at most, kept for 24 hours per profile)
[*]A card for [B]each Wi-Fi radio[/B] under the LAN card: SSID, band, interface, radio temperature, and a picture of the channels in use – e.g. "Main channel 6 + extension 2 = 40 MHz". Folds open for the full details
[/LIST]

(image: rc2-overview-cpu)
(image: rc2-overview-wifi)

[SIZE=5][B]Staying connected[/B][/SIZE]

[LIST]
[*]If the profile has both a home and an external address, the app switches to the external one by itself when you leave home while you're already inside the app – no need to log in again
[/LIST]

[SIZE=5][B]Look and feel[/B][/SIZE]

[LIST]
[*]20 new color palettes, two-color and three-color, all built from Google's Material tones, picked from a strip you scroll sideways in Settings
[*]Sort Devices and IP traffic by A–Z / Z–A or by IP (1 → 254 / 254 → 1); each screen remembers its choice
[*]Speeds stay on one line even with the largest text size
[/LIST]

[SIZE=5][B]Fixes[/B][/SIZE]

[LIST]
[*]DHCP reservations without a MAC address are shown as their own cards, instead of being merged with a device that has a different IP
[/LIST]

As this is a release candidate, bug reports are especially welcome – here or as an issue on GitHub. Thanks to everyone who has tried the app and sent feedback so far!
```
