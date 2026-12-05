# Hosts and limitations

## Known limitations

- **Android phones that cannot advertise over Bluetooth Low Energy.** Mostly older or budget
  devices. The app then says the phone cannot act as a controller.
- **The background connection lasts as long as Android keeps Gametap running.** The foreground
  service makes Android much less likely to end it (see [Using it](usage.md)), but systems such
  as HyperOS may still stop apps in the background, and the host then loses the gamepad. Linux
  reconnects once Gametap is open again; Windows has to pair again, see
  [Windows hosts](#windows-hosts). Hours in the background have not been tested.
- **Descriptor changes.** Hosts cache the descriptor. Remove the device from the host's Bluetooth
  settings, forget the host on the phone, and pair again after any change.
- **No rumble, no Share button.** Hosts can send rumble, which is accepted and ignored. The Share
  button is always released.
- **The host may show the phone's own name and ID.** See [Linux hosts](#linux-hosts).

### Xbox identity

Gametap reports Microsoft's IDs for the Xbox Wireless Controller, model 1914 (`045E:0B13`,
version `0x0509`), in its PnP ID, and that controller's Report Map and report layout. There is no
other way to XInput over Bluetooth: Windows' `xinputhid.inf` binds the XInput driver to a fixed
list of Microsoft IDs, and the Bluetooth Low Energy entries are all Xbox controllers. Hosts then
use their Xbox drivers: XInput on Windows, SDL's Xbox driver in Steam, and on Linux and macOS
whatever they use for that controller. Commercial controllers do the same; a Flydigi Vader 5 Pro in
Bluetooth mode reports `045E:02E0` (Xbox One S).

- **The report must stay byte for byte the same.** Hosts' Xbox drivers read fields at fixed
  offsets. The descriptor comes from ESP32-BLE-CompositeHID (MIT), and the offsets match SDL's
  Xbox Bluetooth parser; `HidDescriptorTest` and `HidReportEncoderTest` pin both.
- **The IDs are Microsoft's.** USB-IF rules reserve a vendor ID to the company it is assigned to,
  and app stores may treat presenting as another company's hardware as misrepresentation. Avoid
  Xbox names and logos in the app and its store listing.
- **Android only. An iPhone cannot take the Xbox identity.** The IDs travel in the PnP ID of the
  Device Information service, and on iOS hosts read the system's own Device Information service,
  which has no PnP ID; an app cannot replace it. Hosts therefore use their generic gamepad driver
  for an iPhone: no XInput on Windows. Windows' generic driver drops the Xbox triggers' Brake and
  Accelerator usages, so the iPhone's report also repeats both triggers as Slider and Dial after
  the Xbox fields, see [Report format](protocol.md#iphone-report). Every control, both triggers
  included, was checked on an iPhone with Windows and Linux hosts.
- **Checked on Windows and Linux with Android; not yet on macOS.** Linux does not always use the
  Xbox IDs: on the first connection after pairing it has none, and later it may use the phone's
  own, see [Linux hosts](#linux-hosts).

### Linux hosts

These were found with BlueZ 5.87 and 5.88. Other desktops and BlueZ versions may differ.

- **It is an Xbox controller to Linux when BlueZ uses the Xbox IDs**, which it does not always,
  see the next points. Checked with BlueZ 5.88 and a Redmi Pad SE. With the Xbox IDs, the kernel binds its `microsoft` driver, and Steam's SDL names it "Xbox Series X
  Controller" with its built-in mapping and Steam's Xbox configuration. Every control arrives in
  evdev, checked one at a time: the 11 buttons (`BTN_SOUTH` to `BTN_THUMBR`), the D-pad as
  `ABS_HAT0X`/`ABS_HAT0Y`, the sticks as `ABS_X`/`ABS_Y` and `ABS_Z`/`ABS_RZ` (about 660 to 64840,
  both directions), and the triggers as analog `ABS_BRAKE` (left) and `ABS_GAS` (right).
- **Linux reconnects by itself, also after Gametap's process ends.** After the PC disconnected
  it, the gamepad was back in 0.55 to 0.65 s (three times); after a force stop and opening
  Gametap again, in 3.7 s. The gamepad kept its Xbox IDs each time; the phone had no classic
  Bluetooth connection to the PC during these tests. A press reached evdev after the restart and
  after 30 s in the background.
- **The first connection after pairing has no IDs.** The gamepad is `0000:0000`, the kernel uses
  its generic HID driver, and Steam names it after the phone ("Redmi Pad SE") with a generic
  mapping. Every control still works. BlueZ 5.88 (`profiles/input/hog.c`) takes the IDs it
  already has for the device when the connection starts, and its `deviceinfo` plugin reads
  Gametap's PnP ID at the same time, too late for that gamepad. Moving Device Information before
  the HID service did not change this. From the next connection on, BlueZ uses the IDs it then
  has on record, see the next point.
- **Later connections use the IDs BlueZ saw last.** BlueZ keeps one vendor and product ID per
  device, written by Gametap's PnP ID or by the phone's own classic Bluetooth record (`038F:1200`
  on the Redmi Pad SE), whichever it read last. It reads the phone's record whenever the phone
  connects over classic Bluetooth, for example for audio (see "Phones send their audio to the
  PC" below, which also turns that off). To get the Xbox IDs back, disconnect
  the gamepad once while the phone has no classic connection to the PC.
- **No new pairing was needed for the Xbox identity.** A PC paired before the change read the
  new Report Map by itself.
- **Gametap sends nothing until pairing is done.** Two bugs, both found with BlueZ 5.88 and fixed:
  - Gametap opened its connection-priority client (see [Latency](latency.md)) as soon as the PC
    connected. During pairing, Android's first read through it got no answer from BlueZ, and 30 s
    later Android dropped the link. Android then kept accepting connections from the PC without
    passing them to Gametap, so the gamepad did not come back until Bluetooth was turned off and
    on on the phone.
  - When the phone was removed only on the PC and paired again, the phone still had its old
    bond, and Gametap restored that host's saved notification setting at once and sent input
    reports 0.08 s after the PC connected, mid-pairing. An HCI capture showed BlueZ then starting
    its GATT client unencrypted, 0.14 s after connecting; its HID reads were refused with
    Insufficient Encryption, it tried each twice and never created the gamepad. In a clean
    pairing BlueZ sent nothing until 0.09 s after encryption.

  Now a bonded host's setting is restored, and the client opened, 1 s after it connects, unless
  it starts pairing first (0.13 to 0.23 s after connecting, four times); a pairing drops the
  saved setting, since the PC turns notifications on again itself. Otherwise the client opens
  when the PC turns on notifications or pairing completes. A clean pairing and pairing again
  after removing the phone only on the PC both then created the gamepad and stayed connected.
  Windows, which does not turn notifications on again when it reconnects, now gets input 1 s
  after connecting; not yet retested on Windows.

- **A pairing agent must be running.** Pairing needs a 6-digit code confirmed on both sides, and
  BlueZ hands that to a separate agent program. GNOME, KDE and shells such as Noctalia include
  one; a bare compositor such as niri does not. Without one, pairing fails with
  `No agent available` in `journalctl -u bluetooth`. Run `bluetoothctl` in a terminal while
  pairing, or start an agent such as `blueman-applet`. An agent registered before bluetoothd
  restarts is lost, so restart the shell or agent after restarting Bluetooth.
- **Phones pair over classic Bluetooth too.** Pairing over Low Energy also gives the host classic
  Bluetooth keys, and BlueZ shows one device with both. A plain connect, including
  `bluetoothctl connect` and most desktop Connect buttons, uses whichever was used last, which is
  often classic. That fails or connects only the phone's audio. To connect the gamepad, open
  Gametap and run `bluetoothctl scan le`: with BlueZ 5.88, the scan alone connected the paired
  gamepad within about a second. Or call, with the phone's device path:

  ```sh
  busctl --system call org.bluez /org/bluez/hci0/dev_AA_BB_CC_DD_EE_FF org.bluez.Bearer.LE1 Connect
  ```

  The path may not match the phone's address: BlueZ 5.88 kept the Redmi Pad SE (address
  `2C:0B:97:23:41:95`) under `dev_5F_90_10_A6_51_C4`, a private address it saw earlier, and the
  address-based path did not exist. `busctl --system tree org.bluez` lists the paths, and the
  `Address` property of each says which one is the phone. Without a scan running, this call timed
  out after 25 s. Once the gamepad has connected, BlueZ reconnects it by itself. To make plain
  connects use Low Energy, set `Experimental = true` in `/etc/bluetooth/main.conf`, restart
  Bluetooth, and set
  `busctl --system set-property org.bluez /org/bluez/hci0/dev_AA_BB_CC_DD_EE_FF org.bluez.Device1 PreferredBearer s le`.
  This last step is untested.
- **If an iPhone stops reconnecting.** When Gametap is closed, the host forgets the gamepad
  service. If the iPhone reconnects to the host in that state, for example after a restart, the
  host no longer reconnects the gamepad. Open Gametap and connect as above.
- **Phones send their audio to the PC.** PipeWire lets phones use the PC as a speaker and call
  headset by default, and the phone then plays game sounds through the PC. To turn that off for
  all phones while keeping Bluetooth headphones working, create
  `~/.config/wireplumber/wireplumber.conf.d/51-no-phone-audio.conf` with
  `monitor.bluez.properties = { bluez5.roles = [ a2dp_source hfp_ag bap_source ] }` and run
  `systemctl --user restart wireplumber`.
- **The gamepad may show the phone's name and ID.** BlueZ names the gamepad after the phone, and
  its ID can be none, the phone's own (for example Apple 004C:7504) or Gametap's, see the first
  points. The ID can change between connections, so Steam may treat it as a new controller. Apps
  cannot change this; the fix would be in BlueZ, for example by creating the gamepad again when
  the PnP ID arrives, or by preferring the Low Energy PnP ID for a Low Energy gamepad.

### Windows hosts

These were found on Windows 11 with an Intel adapter and a Redmi Pad SE, reading the gamepad
through XInput, Windows.Gaming.Input, winmm (what `joy.cpl` shows) and the SDL 3.5 that Steam
ships.

- **It is an Xbox controller to Windows.** Add the phone in Bluetooth settings and confirm the
  code on both sides. Windows loads its XInput driver for it ("Bluetooth LE XINPUT compatible
  input device", `xinputhid`), and Windows.Gaming.Input counts it as an Xbox `Gamepad`.
- **XInput reads every control.** Buttons, D-pad with diagonals, analog triggers (0 to 255) and
  both sticks to full travel, checked one at a time. As with any Xbox controller, XInput does not
  report the Home (Xbox) button; Windows keeps it for the Game Bar.
- **Steam recognizes it without setup.** SDL names it "Xbox Series X Controller" with its built-in
  mapping, and reads every control, including Home and analog triggers.
- **DirectInput works in the foreground.** `joy.cpl` shows every control, with the layout every
  Xbox controller has there: five axes, both triggers sharing one (Z) in opposite directions, so
  DirectInput games cannot tell both pulled from neither. A background program reading winmm got
  no input while XInput did, so test with the window in front.
- **Leaving Gametap keeps the gamepad.** It stayed connected and present in Windows through
  60 s in the background, and an A press right after coming back reached XInput.
- **Windows reconnects by itself while Gametap's services stay up.** After **Stop** → **Start**
  (when Gametap still had Stop),
  Windows connected 0.2 s after advertising began; after the PC's Bluetooth went off and on, it
  connected 7.5 s after the radio returned. An A press reached XInput after each (each case tried
  once). Two things made this work:
  - **Windows does not turn notifications on again when it reconnects**, as the Bluetooth spec
    allows for a bonded device. Gametap used to wait for that, so Windows did reconnect, but
    Gametap kept showing "Waiting for a host" and sent nothing. Gametap now saves the setting for
    each bonded host and restores it 1 s after that host connects, unless it pairs again (see
    [Linux hosts](#linux-hosts)); unpairing on the phone, or pairing again, forgets it. With
    nothing saved for a bonded host it counts as on: after Gametap was reinstalled while Windows
    stayed paired, Windows showed a connected controller that got no input until this, and then
    an A press got through. The 1 s delay held up with Windows: reconnects after its radio came
    back, after Back and reopening, and a fresh pairing all ended with input reaching XInput.
  - **Stop kept the services** (Gametap has no Stop any more, see below). It dropped the
    link and stopped advertising, and the link went down 1.1 s after **Disconnect**. Closing Gametap's GATT server
    removes the services, Windows then deletes the gamepad device, and with it gone Windows does not reconnect, even while it sees
    the phone advertising.
- **A congested link could leave the gamepad silent for good.** Gametap sends one report, then
  waits for Android to confirm it before the next. Android's GATT service holds those
  confirmations back while a server is congested and releases them when congestion clears. Three
  times, the link to Windows became congested about 1 s before Windows dropped it, the clear never
  came, and no confirmation reached Gametap again, across every later reconnect: it showed
  connected but sent nothing. Gametap now stops waiting after 3 confirmations are missing for
  100 ms each, and waits again if one arrives. In that mode it sent about 57 reports a second with
  none refused, and in 30 rounds of Back and reopening (Windows dropped the link in 4), 28 got
  every A press through; the other 2 lost presses while Windows was dropping the link.
- **The phone's 2.4 GHz Wi-Fi made the link drop.** The drops above were all supervision
  timeouts: neither side heard the other for 5 s. With the Redmi Pad SE on a 2.4 GHz network
  (802.11n, −64 dBm), each 10 minutes untouched with Gametap in front had 6, 9 and 4 of them,
  also with Gametap sending only every 500 ms and with the tablet moved closer. With the tablet's
  Wi-Fi off, and with it on a 5 GHz iPhone hotspot (802.11ac, 5745 MHz), there were none in 10
  minutes each. The PC stayed on 2.4 GHz Wi-Fi throughout. Phones share one radio between Wi-Fi
  and Bluetooth, and an app cannot change how it is shared, so Gametap says so instead: after a
  link drops while the phone is on 2.4 GHz Wi-Fi, a banner suggests a 5 GHz network or Wi-Fi off,
  until dismissed or until the phone is off 2.4 GHz at the next connection.
- **Windows does not reconnect after Gametap's process ends while connected, or after the
  phone's Bluetooth restarts.** Both close the GATT server under a connected host, so Windows
  deletes the gamepad device as above. In 45 to 90 s afterwards, no connection attempt reached
  the phone, also with a scan running on the PC. Windows Settings has no Connect button for a
  paired Low Energy device; a program can connect it, see below. The foreground service makes the
  process ending rare. Ending while no host is connected can do the same: once, **Stop** then
  Force stop then **Start gamepad** (now opening Gametap) reconnected in 0.56 s, but when Windows connected during the
  gap (see the next point), it found no HID service, removed the gamepad and stopped connecting.
  Bringing it back with the program below then gave a generic HID game controller, not an XInput
  one. A user's force stop also needed pairing again.
- **Gametap says when Windows has probably forgotten it.** It saves the host while a link is up
  and clears it when the link drops. If Gametap starts with a host still saved, or Bluetooth goes
  off under one, the banner says the PC has probably forgotten the controller and to remove the
  phone in Windows and add it again; this showed after the process was killed under Windows, and
  Windows had indeed removed the gamepad. If the last paired host has not reconnected after 60 s
  of advertising, a milder banner says it may have; Windows once took 38 s to reconnect after its
  radio came back.
- **Microsoft Swift Pair did not work on the test PC, so Gametap does not use it.** It would
  make adding the phone again one click. Twice, with Swift Pair notifications on and the phone
  removed in Windows, no notification appeared, also with the tablet next to the PC. The second
  try followed Microsoft's guideline as far as an app can: manufacturer data for company 0x0006,
  `03 00 80` then the phone's name, in the advertisement itself (Windows does not scan actively),
  connectable, general discoverable, every 100 ms, from a fresh address. A passive scan on the PC
  received exactly that, at −60 to −63 dBm. Microsoft says Swift Pair also needs support in the
  PC's Bluetooth radio; the PC was on a Windows Insider build (26300).
- **Windows kept reconnecting while the gamepad was stopped**, which is why Gametap has no Stop
  any more. It connected every 10 to 30 s although the phone was not advertising for Gametap,
  probably through the phone's other connectable advertising. Gametap dropped each link, but the
  link stayed up 2.3 to 2.5 s (5 s before Gametap waited 300 ms between Android's connect and
  cancel calls), and Windows loads the gamepad 0.7 s after the link comes up, so Steam showed it
  connect and disconnect each time. Removing the services while stopped would end this, but makes
  Windows delete the gamepad as above.
- **A program can reconnect it without pairing again.** Asking Windows for the phone's GATT
  services (`BluetoothLEDevice.GetGattServicesAsync`) connects it, and the gamepad comes back.
  Windows connects to the last address it saw for the phone, so this needs the phone to keep its
  private address: Gametap keeps one advertising set for as long as Bluetooth stays on, and the
  Redmi Pad SE then kept its address for at least 22 minutes across 11 **Stop** → **Start**
  cycles, with 10 of 11 connections succeeding without a scan. When Gametap still started a new
  advertisement each time, 14 attempts in a row failed with "Unreachable" until a 3 s scan showed
  Windows the new address. Android rotates the address every 7 to 15 minutes by default, and
  after Bluetooth off and on it is new. After such a connection, Windows turned notifications on
  itself 7 s later, and Gametap saved the setting from then on.
- **Some connections fail at the radio.** In one attempt the link came up, the PC's controller
  never answered the phone's feature request, and the link dropped after the 40 s link-layer
  timeout.
