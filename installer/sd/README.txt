MIBDash @VERSION@ - SD card / USB stick for installing through the Red Engineering Menu (REM)
=================================================================================
The card or USB stick (FAT32) must hold metainfo2.txt and the MIBDash folder in its root.

LANGUAGE
To get the green menu (GEM), the messages and the cluster menu in English,
create an empty file EN.txt in the MIBDash folder on the card before
installing. PL.txt switches back to Polish. Without either file the previous
choice stays (first install: Polish). Restart the MMI after changing it.

INSTALL / UPDATE / REINSTALL (the same steps)
1. Ignition on (best with the engine running or a charger connected).
2. Card into slot SD1 (a USB stick into a USB port).
3. Open the red menu (REM): hold the upper-left button next to the knob and
   BACK together for a few seconds (A6/A7 C7 FL) -> Software update ->
   Update (bottom right) -> SD card 1 (or USB) -> MIBDash. Wait until it finishes.
   Module list: MIBDash "OK" -> Continue.
4. The MMI restarts. When it checks versions, choose Cancel.
5. When the MMI has fully started, restart it: hold MENU, the centre knob and
   the upper-right button together until the screen goes dark. MIBDash works
   only after this.
6. Result: MIBDash/install_result.txt on the card (last line: DONE).
   Backup of what changed: MIBDash_backup/<number> in the card's root.
Reinstalling over an installed MIBDash is safe: it works as an update,
settings and records stay.

UNINSTALL
- in the MMI: GEM > MIBDash > MIBDash_uninstall > step 1, then step 2 within 60 s, or
- from the card: create an empty file UNINSTALL.txt in the MIBDash folder and
  run Update as for installing (then DELETE that file from the card).

LOGS FOR THE AUTHOR
- GEM > MIBDash > 4. Save logs to the SD card (folder MIBDash_logs), or
- from the card: a LOGS.txt file in the MIBDash folder + Update (then delete it).
The logs include the MIBDash OBD module's log when the module is connected.

MMI SOFTWARE OTHER THAN K3663
The installer changes nothing, it only checks compatibility and saves the
result (install_result.txt) and the folder MIBDash_backup/<number>/diagnostyka.
Send them to the author.

CLUSTER MENU
Opens by itself when the cluster switches to the NAV tab (autostart), also
without the MIBDash OBD module - the values then show "--" until it connects.
Open: click the roller on the NAV tab; close: hold the roller.

MMI WI-FI NETWORK (for setting up the MIBDash OBD module)
GEM > MIBDash > 5. MMI Wi-Fi network - shows the MMI hotspot's name and password
(on screen only, not in any log). Useful on units without Audi connect (no SIM
card slot), whose menu does not show them.
MIBDash keeps the hotspot on by itself: if the MMI Wi-Fi radio is off (as on
some units without a Wi-Fi menu), MIBDash switches it on - after the MMI start
and every 2 min until the module connects. It never switches an MMI used as a
Wi-Fi client (connected to a phone). To stop this: GEM > MIBDash >
MIBDash_options > W3 (W2 turns it back on).

MIBDash OBD module program: the new version is on this card. After installing:
GEM > MIBDash > MIBDash_options > 4. Update MIBDash OBD (also while driving).

Uses: the metainfo2 header from MQB Coding MIB2 Toolbox (MIT, mib2-toolbox.LICENSE.txt),
the install scheme of MIB Cluster Map (GPLv3), the stream-player from MIB
Cluster Map (GPLv3, files/stream-player.NOTICE.txt).
