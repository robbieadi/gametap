# Using Gametap

## Using it

1. Open Gametap and allow the Bluetooth prompts. It opens straight on the gamepad, always in
   landscape, and the phone starts advertising. A banner under the status says how to pair, or
   what is wrong, with **Try again** after a refused permission or an error.
2. On the host, open Bluetooth settings and pair with the phone. Both sides show a 6-digit code;
   confirm it on both. On Linux this needs a pairing agent, see [Linux hosts](hosts.md#linux-hosts).
3. The banner goes away when the host connects.

After the first pairing, a Linux host reconnects by itself, usually within a second of opening
Gametap. Windows does too while Gametap keeps running, see [Windows hosts](hosts.md#windows-hosts).

On Android, the gamepad stays connected while Gametap is in the background, for example after
Home or locking the phone. Every control is released, reports slow to one every 500 ms, and the
link asks the host for a slower, cheaper connection interval; coming back restores the fast one,
and the gamepad works at once. If the host disconnects meanwhile, Gametap advertises again only
when it is back on screen.

There is no Stop. Once started, the gamepad stays on and the host stays connected; leave with
Home or Back, and away from the gamepad screen every control is released, so the host gets no
input. Disconnecting instead made Windows reconnect every 10 to
30 s, see [Windows hosts](hosts.md#windows-hosts). The gamepad ends when the phone goes out of range, or
with Gametap's process.

While the gamepad is on, Android shows a "Gamepad is on" notification with the connection; it is
a foreground service, which keeps Android from ending Gametap in the background. On the Redmi Pad
SE, Gametap then ran at OOM priority 50 in the background instead of 900, the first to be killed.
Gametap asks for permission to post it; refusing hides the notification but changes nothing else.
Swiping Gametap away from Recents closes only the screen: the gamepad stays on and connected,
and the Redmi Pad SE kept the process through that swipe once the service ran (the host stayed
connected for the minute it was watched). A crash disconnects first, for up to 2 s; that path is
untested.

If Bluetooth is turned off, the status says so, and the gamepad starts again when Bluetooth comes
back on and Gametap is on screen.

On iOS the gamepad keeps running in the background. If you close Gametap from the app switcher
or restart the phone, a Linux host may stop reconnecting, see [Linux hosts](hosts.md#linux-hosts).

Tap the connection status at the top of the gamepad to open the menu, where you switch layouts
or edit the current one. To leave, use Home or Back.

### Sticks and haptics

Each stick has its own settings, saved with the layout. Select a stick in the layout editor to set
its **deadzone** (0 to 40% of its travel sends nothing), its **sensitivity curve** (linear, or up
to 3 for finer control near the center) and whether it is **floating**, centered where the thumb
lands instead of at its drawn position. Tap **Haptics** in the editor to turn the vibration on
press on or off for the layout; the button is hidden on devices that cannot vibrate.

### Gyro

Gyro drives outputs by tilting the phone. In the layout editor, **+ Add** › **Gyro button** adds a
gyro button that aims with the right stick while held, and selecting a gyro button shows its
settings. Each stick takes the horizontal tilt, the vertical
tilt or both; each trigger takes one direction of one axis, such as "pulls when tilted right". One
tilt can drive several outputs. Horizontal is either steering (turning the phone like a wheel) or
turning (around its vertical axis).

The gyro button's action sets the mode, one per layout:

- **Gyro while held**: gyro works while the button is held.
- **Gyro on/off**: a press turns gyro on and the next turns it off. It starts off with each layout.
- **Gyro always on**: gyro is on whenever the gamepad is open, and a press recenters it.

Tilt is measured from the angle the phone has when gyro turns on, or when it is recentered. A
layout can have several gyro buttons, and volume keys can take gyro actions too, but they must all
use the same mode and they share one set of settings. A layout without a gyro button or key has
no gyro.

Gyro adds to the touch stick, after the stick's response curve, and a gyro trigger and a touch
trigger take the higher value.

The sensor is Android's game rotation vector (gyroscope and accelerometer, no compass), read at
200 Hz only while the gamepad is on screen and the layout has a gyro button and gyro bindings. Devices without a
gyroscope, such as many budget tablets, fall back to the accelerometer alone. It measures
steering and forward/back tilt from the direction of gravity, smoothed over about 20 ms to hide
the phone's own movement, and cannot measure turning. The editor says when this applies. While gyro is active
the input keeps changing, so reports go out at the 8 ms cap instead of the 16 ms keep-alive.

On iOS the sensor is CoreMotion's device motion, also gyroscope and accelerometer without the
compass, at 100 Hz. Every device iOS 16 runs on has a gyroscope, so there is no fallback.

### Volume keys

Tap **Keys** in the layout editor to bind the volume keys. Each key can send any action a button
can, including the gyro ones, and sends it while held. A bound key no longer changes the volume
while the gamepad is on screen; an unbound key still does, and both keys change the volume again
while the menu is open. Volume keys have no on-screen control, so no button lights up and there is
no haptic tick.

Volume keys are slower than on-screen buttons. Android holds each press back about 150 ms, on
both keys, to check for shortcuts such as volume down + power, and no app setting turns that off.
Measured on a Redmi Pad SE from 50 presses (`adb logcat -s GametapKeys` logs each one): a held
press reached the app after 153 to 155 ms, the release after 3 to 6 ms. A tap released before
that wait ends arrives as a press and release a few milliseconds apart, so every press is held
for at least 40 ms to make sure the host sees it. Use the keys for actions where timing matters
less, such as gyro hold or recenter. An accessibility service would get the keys before the
wait; it is not built.

Android only. iOS has no public API for the volume keys: the usual workaround watches the system
volume, which cannot tell a hold from a press and still changes the volume. The editor hides
**Keys** on iOS.

To check the result on a host, use <https://hardwaretester.com/gamepad>, Steam controller
settings, or `evtest` / `jstest` on Linux.
