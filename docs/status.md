# Device test status

What has been checked on which device and host. For how each was measured, see the linked sections.

| Part | State |
|------|-------|
| Shared code (HID, input, sender, connection logic) | Unit tested |
| Android app with a Linux host | Pairs, reconnects and sends buttons on a Redmi Pad SE and a Galaxy A54, see [Latency](latency.md). Every control was tested one at a time on the Redmi Pad SE over classic Bluetooth, over Low Energy with a Windows host, and again over Low Energy with a Linux host after Gametap took the Xbox identity, see [Linux hosts](hosts.md#linux-hosts) |
| Multi-touch | Unit tested in the tracker. On the Redmi Pad SE over Low Energy, up to five fingers at once (both sticks, D-pad, a trigger and buttons) each held their own control while others were pressed, moved and released |
| Leaving the app and coming back | The gamepad stays connected; tested for 60 s on the Redmi Pad SE with a Windows host, see [Using it](usage.md). Bluetooth off and on tested three times in a row. A foreground service keeps the app running; swiping it away from Recents leaves the gamepad connected, tried once for 60 s |
| Volume keys | Used on a Redmi Pad SE; about 150 ms slower than on-screen buttons, see [Volume keys](usage.md#volume-keys) |
| Gyro | Tilt math and controls unit tested. iOS reader checked against CoreMotion's gravity on an iPhone 13 mini. Tilting tried on a device on both Android and iOS |
| Windows hosts | Windows 11 with an Intel adapter. The Redmi Pad SE pairs as an Xbox Wireless Controller and gets Windows' XInput driver. Every control arrives correctly through XInput, DirectInput (`joy.cpl`) and Steam's SDL, which recognizes it without setup. Leaving Gametap keeps the connection. Windows reconnected by itself after **Stop** → **Start**, when Gametap still had Stop, and after its own Bluetooth goes off and on (each tried once), but **not after Gametap's process ends or the phone's Bluetooth restarts**, see [Windows hosts](hosts.md#windows-hosts). An iPhone cannot be an Xbox controller and gets the generic gamepad driver instead, see [Xbox identity](hosts.md#xbox-identity); every control arrives, including both triggers on the axes it adds for that driver |
| macOS host | An iPhone pairs; input not tried. Android not tried |
| iOS as a gamepad | Runs on an iPhone 13 mini. Every control checked one at a time with Windows and Linux hosts; pairs with macOS. A generic gamepad, never an Xbox controller. Latency not measured, see [iOS risks](protocol.md#ios-risks) |
