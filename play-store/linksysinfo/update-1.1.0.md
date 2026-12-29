# linksysinfo.org — 1.1.0 update post (Open Beta)

Where to post: as a **reply** in the existing Troks Tomato Router Remote thread
(Tomato Firmware → FreshTomato). If you'd rather open a new thread, the title is below.

The forum runs XenForo, so the body uses **BBCode**. In the editor, switch to BBCode mode
(the `[ ]` button in the toolbar) before pasting, or the tags will show up as text.

Screenshots (demo mode, no real IPs): `play-store/linksysinfo/images/1.1.0/`
- `firmware_popup.png` – the new firmware update popup
- `overview_firmware_card.png` – the firmware card on Overview
- `monitor_live_router_data.png` – Monitor → Live router data
Attach with **Attach files → Insert → Full image** where the `(image: …)` notes are.

---

## Title (only for a new thread)

```
Troks Tomato Router Remote 1.1.0 (Open Beta) – firmware check, per-WAN cards, router data options
```

## Body (BBCode)

```
Hi everyone,

[B]Troks Tomato Router Remote 1.1.0[/B] is now in the [B]Open Beta[/B] channel on Google Play. The official 1.0.0 release stays as it is; this beta is for testing new changes first. It is the free, open-source Android app for FreshTomato and Tomato64 routers, and nothing needs installing on the router.

[URL='https://play.google.com/store/apps/details?id=com.troks.tomatorouter.remote']Google Play[/URL] · [URL='https://github.com/liortrok-hue/troks-tomato-router-remote']Source on GitHub (GPLv3)[/URL]

What changed since 1.0.0:

[SIZE=5][B]New[/B][/SIZE]

[LIST]
[*][B]Router firmware check:[/B] a popup tells you when a newer FreshTomato version is available, with a Download button (image: firmware_popup.png)
[*][B]Live router data:[/B] a Customize sheet to choose which graphs to show and change their order (image: monitor_live_router_data.png)
[*][B]Multiple WAN connections:[/B] each extra WAN now has its own card on Overview with status, IP, type, gateway and DNS
[/LIST]

[SIZE=5][B]Fixes[/B][/SIZE]

[LIST]
[*]Wi-Fi channel on 40 MHz and wider networks is centred on the correct channel (e.g. "Channel 11 · 40 MHz / Main channel 13 + extension 9")
[*]Tomato64: the NVRAM graph is hidden, because NVRAM is simulated there and "how full" means nothing
[*]Tomato64 (2026.v4 / x86): the CPU temperature now comes from the CPU's thermal zone, not always the first one
[*]Tools → Command → CPU temperature works on Tomato64 (same source as Overview)
[*]Devices and Tools → Command: DHCP leases are read from the dnsmasq lease file set in the router config, instead of assuming /var/lib/misc
[/LIST]

[B]This is a beta.[/B] Several of these fixes were checked only on the emulator or against sample data, not on a real Tomato64 or multi-WAN router. If you have one, please try it and reply here with what you see (router model, firmware version, and whether the change works). Thank you for testing!
```
