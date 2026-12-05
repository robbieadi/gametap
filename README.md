# Gametap

[![CI](https://github.com/robbieadi/gametap/actions/workflows/ci.yml/badge.svg)](https://github.com/robbieadi/gametap/actions/workflows/ci.yml)
[![iOS build](https://github.com/robbieadi/gametap/actions/workflows/ios.yml/badge.svg)](https://github.com/robbieadi/gametap/actions/workflows/ios.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS-3DDC84)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

**Gametap turns an Android or iOS phone into a Bluetooth gamepad.** It is a standard Bluetooth
Low Energy gamepad (HID over GATT), so the host needs no driver and no companion app. An Android
phone presents itself as an Xbox Wireless Controller, so Windows gives it XInput and games and
Steam pick it up like a real controller. An iPhone cannot take that identity and is a generic
gamepad instead, see [Xbox identity](docs/hosts.md#xbox-identity).

Built with **Kotlin Multiplatform** and **Compose Multiplatform**. The HID descriptor, report
encoding, input handling and UI are shared between Android and iOS. Platform code covers the
Bluetooth transport, motion sensors and system services.

<!-- Add a screenshot or GIF of the gamepad in landscape here, e.g. docs/images/gamepad.png -->

## Features

- **No driver or companion app on the host.** The phone pairs as a standard Bluetooth gamepad.
  Tested on Windows and Linux, where an Android phone gets Windows' native XInput driver; an
  iPhone also pairs with macOS.
- **Customizable layouts.** A layout editor for moving, resizing and adding controls, with
  per-stick deadzone, response curve and floating sticks.
- **Multi-touch.** Every finger holds its own control; tested with five at once.
- **Gyro aiming and steering.** Tilt the phone to drive the sticks or triggers, with hold,
  toggle and always-on modes.
- **Volume keys as buttons** on Android.
- **Stays connected in the background**, kept alive by a foreground service on Android.

## Engineering highlights

The difficult part of this project was getting reliable, low-latency input out of phone
Bluetooth stacks that were never meant to act as a gamepad. Some of the problems it solves:

- **Moving from Classic Bluetooth to BLE after measuring latency.** The first version used
  Classic Bluetooth HID. Measurements showed Samsung phones putting the link into *sniff mode*,
  a power-saving state that stalled presses and occasionally lost them, and apps cannot turn it
  off. I moved the transport to BLE HID over GATT, which has no sniff mode. On a Galaxy A54 the
  spread between the fastest and slowest press went from 391 to 709 ms (Classic, phone connected
  to the PC) to 12 to 42 ms (BLE, phone Wi-Fi off). → [Latency](docs/latency.md)
- **Asking for a faster link through an API that doesn't allow it.** Android gives a GATT server
  no way to request a short connection interval. Gametap opens a second GATT *client* back to
  the host on the same link and requests high priority from that side (11.25 to 15 ms).
- **Getting XInput without a driver.** Windows binds XInput only to a fixed list of Microsoft
  device IDs. On Android, Gametap presents those IDs and reproduces the Xbox Wireless
  Controller's HID report descriptor and report layout byte for byte, at the offsets SDL's parser
  reads, and unit tests pin both.
  → [Report format](docs/protocol.md)
- **A HID device on iOS, which has no API for one.** iOS has no public HID peripheral role, so
  `IosHogpTransport` builds the HID GATT service by hand with CoreBluetooth. Windows and Linux
  hosts recognize the result as a gamepad, and every control works. iOS keeps its own Device Information service, which has no
  PnP ID, so hosts never see an iPhone as an Xbox controller. The iPhone's reports repeat both
  triggers on standard axes, which Windows' generic gamepad driver keeps.
- **Paced reports.** Reports are capped at one per 8 ms, with a 16 ms keep-alive repeat while
  the gamepad is on screen and 500 ms away from it. A newer report replaces one still waiting to
  go out.
- **Diagnosing Wi-Fi coexistence.** Phones share one radio between Wi-Fi and Bluetooth, and on
  a Redmi Pad SE 2.4 GHz Wi-Fi made a Windows link drop 4 to 9 times in 10 minutes. When a link
  drops while an Android phone is on 2.4 GHz Wi-Fi, Gametap suggests a 5 GHz network or Wi-Fi off.

## Architecture

```mermaid
flowchart LR
    subgraph common["commonMain (shared Kotlin)"]
        UI["Compose UI<br/>gamepad + layout editor"] --> Tracker["GamepadTouchTracker<br/>multi-touch"]
        Keys["VolumeKeyPresses"] --> Tracker
        Gyro["GyroController"] --> State
        Tracker --> State["InputStateHolder<br/>GamepadState"]
        State --> Sender["ReportSender<br/>8 ms cap, keep-alive"]
        Sender -- "encode" --> Encoder["HidReportEncoder<br/>Xbox report layout"]
        Sender --> Transport{{"HidTransport<br/>interface"}}
    end
    Transport --> Android["AndroidHogpTransport<br/>BluetoothGattServer"]
    Transport --> iOS["IosHogpTransport<br/>CoreBluetooth"]
    Android -- "BLE HID over GATT" --> Host["Host PC<br/>XInput / SDL / evdev"]
    iOS -- "BLE HID over GATT" --> Host
```

| Path | Contents |
|------|----------|
| `composeApp/src/commonMain` | HID descriptor and encoder, input handling, gyro math, layouts, session logic, Compose UI, view models |
| `composeApp/src/androidMain` | BLE GATT server transport, foreground service, sensors, volume keys |
| `composeApp/src/iosMain` | CoreBluetooth transport, CoreMotion sensor |
| `composeApp/src/commonTest` | Unit tests for the shared code |
| `androidApp/` | Thin Android shell: manifest, `Application`, `MainActivity` |
| `iosApp/` | SwiftUI entry point and XcodeGen spec |

`androidApp` is a separate module because AGP 9 does not allow `com.android.application`
alongside the Kotlin Multiplatform plugin.

**Tech stack:** Kotlin 2.4, Compose Multiplatform, Coroutines and Flow, Koin,
kotlinx.serialization, Android BLE GATT server, CoreBluetooth and CoreMotion through
Kotlin/Native, Gradle 9 with AGP 9, and GitHub Actions.

## Testing

**205 unit tests** cover the shared code: the HID descriptor and byte-level report encoding, the
multi-touch tracker, deadzone and response curves, gyro tilt math, report pacing, layout
serialization and validation, and the connection logic. CI runs them, ktlint and Android Lint
on every push and pull request.

The app has also been tested by hand on real hardware: a Redmi Pad SE, a Galaxy A54 and an
iPhone 13 mini. Both platforms were checked control by control against Windows 11 and Linux
(BlueZ) hosts, through XInput, DirectInput, Steam and `evtest`, and gyro tilting was tried on
both. An iPhone also pairs with macOS; input there is untested. On Android, latency was measured
end to end with injected touches and evdev timestamps.
→ [Device test status](docs/status.md)

## Build

Requires JDK 17+ and the Android SDK with platform 37.

```sh
./gradlew :composeApp:testAndroidHostTest   # unit tests
./gradlew ktlintCheck :androidApp:lintDebug # ktlint and Android Lint (ktlintFormat fixes style)
./gradlew :androidApp:assembleDebug         # APK in androidApp/build/outputs/apk/debug/
./gradlew :composeApp:compileKotlinIosArm64 # type-checks iosMain, also on Linux
```

iOS needs a Mac with Xcode:

```sh
brew install xcodegen
cd iosApp && xcodegen generate && open iosApp.xcodeproj
```

Set your signing team in Xcode, then run on a real device. The simulator has no Bluetooth.

### iOS without a Mac

The **iOS build** GitHub Actions workflow builds an unsigned `Gametap.ipa` on a macOS runner.
Run it by hand from the Actions tab (**iOS build** → **Run workflow**). Download the `Gametap-ipa` artifact from the run, unzip it, then sign and install
the `.ipa` from Windows with [Sideloadly](https://sideloadly.io) or AltStore and your Apple ID,
with the iPhone connected by USB. On iOS 16 and later, also turn on **Settings → Privacy &
Security → Developer Mode**.

With a free Apple ID the install expires after 7 days and at most 3 sideloaded apps can be
installed at once. With the paid Apple Developer Program it lasts a year.

## Documentation

- [Using Gametap](docs/usage.md): pairing, background behavior, sticks, haptics, gyro and volume keys
- [Hosts and limitations](docs/hosts.md): Windows and Linux host behavior, the Xbox identity and known limitations
- [Latency](docs/latency.md): measurements and why the transport is BLE
- [Report format and iOS](docs/protocol.md): byte layout of the input report and iOS-specific risks
- [Device test status](docs/status.md): what has been verified on which device

## License

Copyright (C) 2026 Robbie Ardiansyah

Gametap is free software: you can redistribute it and/or modify it under the terms of the GNU
General Public License as published by the Free Software Foundation, either version 3 of the
License, or (at your option) any later version. See [LICENSE](LICENSE).
