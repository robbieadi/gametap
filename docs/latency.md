# Latency


Measured against a Linux PC from injected presses of A (`input motionevent` over adb, 0.7 s
apart), comparing the phone's clock when the app had received the touch with evdev's time on the
PC. The clocks were synced over adb to within about 6 to 8 ms, so the table gives the spread
between the fastest and slowest press in each run of 15, which does not depend on that sync.
Every press arrived.

| Device | Transport | Presses | Spread per run | Notes |
|--------|-----------|---------|----------------|-------|
| Redmi Pad SE | Low Energy | 75 | 17 to 64 ms | Mostly within 20 ms; 2 presses near 60 ms |
| Galaxy A54 | Low Energy, phone Wi-Fi off | 60 | 12 to 42 ms | |
| Galaxy A54 | Low Energy, phone Wi-Fi on | 60 | 47 to 270 ms | Two of four runs had stretches of 100 to 250 ms delays, see below |
| Galaxy A54 | Classic, before the move | 30 | 391 to 709 ms | Phone connected to the PC |
| Galaxy A54 | Classic, before the move | 30 | 31 to 36 ms | PC connected to the phone |
| Redmi Pad SE | Classic, before the move | 30 | 22 to 49 ms | |
| Redmi Pad SE | Low Energy, Windows host | 30 | 52 to 71 ms | Mostly within ±15 ms; one press per run 36 to 55 ms late. Measured differently, see below |

**Windows.** The Windows run injected presses through a virtual touchscreen (`uinput`) on a fixed
700 ms schedule and compared each report's arrival on the PC with that schedule, so the spread
also includes any jitter in the injection. Every press arrived.

**Why Low Energy.** Classic Bluetooth HID puts an idle link into sniff mode, a power saving state
where the radio only wakes at intervals. Samsung phones let it sleep for up to 750 ms, and kept
doing so while reports were flowing. That stalled presses and occasionally lost them. It was
worst when the PC was central, the side that runs the radio schedule, and Linux takes that role
whenever the phone connects, because BlueZ's audio services ask for it. Apps cannot choose the
role or turn sniff off. Low Energy has no sniff mode: the host polls at a fixed connection
interval and a report goes out at the next poll, whichever side connected.

**Phone Wi-Fi.** Phones share one radio between Wi-Fi and Bluetooth, which take turns. On the
Galaxy A54, with Wi-Fi on, delays rose to 100 to 250 ms for stretches of several seconds, then
recovered; with Wi-Fi off, every run stayed within 42 ms, on the same build and connection. The
Redmi Pad SE, tested with Wi-Fi on, only had occasional presses near 60 ms. Whether moving the
phone to 5 GHz Wi-Fi is enough has not been tested. If a phone stutters, try it with Wi-Fi off.

**Connection interval.** Android gives a GATT server no way to ask for a short interval, so
`AndroidHogpTransport` also opens a GATT client back to the host on the same link and requests high
priority (11.25 to 15 ms). Samsung's Bluetooth log shows Linux starting the link at 45 ms; once
the request has been accepted, BlueZ saves it and later connections start at 15 ms. Without the
request the A54's spread was 85 to 102 ms against 43 to 70 ms with it, but both were measured with
the phone's Wi-Fi on, so treat that comparison as rough.

**Report pacing.** Reports are capped at one per 8 ms, and `ReportSender` repeats the last report
every 16 ms while the gamepad screen is open. The repeat was added because classic Bluetooth
fell into sniff mode on an idle link. On Low Energy it still helps a little: on the Redmi Pad SE,
with it the p90 was 18 ms above the fastest press (90 presses), without it 28 ms (45 presses). Away
from the gamepad screen it repeats every 500 ms instead, see [Using it](usage.md). Both intervals count from when a send starts. Android allows one
notification in flight, so a newer report replaces one still waiting to go out.
