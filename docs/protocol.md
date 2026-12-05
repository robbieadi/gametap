# Report format and iOS

## Axis mapping

Input report 1 is the Xbox Wireless Controller's, 16 bytes after the report ID (20 on an iPhone,
see [iPhone report](#iphone-report)), little-endian. Do
not change it: hosts' Xbox drivers read it by offset, see [Xbox identity](hosts.md#xbox-identity).

| Bytes | Field | HID usage | Values |
|-------|-------|-----------|--------|
| 0-3 | Left stick X, Y | X, Y | 0 to 65535, center 32768 |
| 4-7 | Right stick X, Y | Z, Rz | 0 to 65535, center 32768 |
| 8-9 | Left trigger | Brake | 0 to 1023 |
| 10-11 | Right trigger | Accelerator | 0 to 1023 |
| 12 | D-pad | Hat switch | 1 to 8 clockwise from up, 0 released |
| 13-14 | Buttons | Buttons 1 to 15 | bits below |
| 15 | Share | Consumer Record | always 0 |

| Bit | 0 | 1 | 3 | 4 | 6 | 7 | 10 | 11 | 12 | 13 | 14 |
|-----|---|---|---|---|---|---|----|----|----|----|----|
| Button | A | B | X | Y | LB | RB | Select (View) | Start (Menu) | Home (Xbox) | L3 | R3 |

Output report 3 carries rumble (four magnitudes, 0 to 100). Gametap acknowledges and ignores it.

### iPhone report

An iPhone is never seen as an Xbox controller, see [Xbox identity](hosts.md#xbox-identity), so
hosts use their generic gamepad driver, and Windows' drops the Brake and Accelerator usages. The
iPhone publishes `HidDescriptor.bytesWithTriggerAxes` instead, and its input report is 20 bytes:
the 16 above, unchanged, then both triggers again on Generic Desktop axes.

| Bytes | Field | HID usage | Values |
|-------|-------|-----------|--------|
| 16-17 | Left trigger | Slider | 0 to 1023, copy of bytes 8-9 |
| 18-19 | Right trigger | Dial | 0 to 1023, copy of bytes 10-11 |

Windows passes Slider and Dial on. Linux maps them to `ABS_THROTTLE` and `ABS_RUDDER`, which SDL's
automatic mapping leaves alone, so it keeps using `ABS_BRAKE` and `ABS_GAS`.

## iOS risks

iOS has no public HID device role, so `IosHogpTransport` builds the HID GATT service by hand,
with the same layout as Android, plus the trigger axes above. What has been seen on an iPhone so
far:

- Apple has reportedly reserved the HID service for the system. With full 128-bit UUIDs, iOS
  published it with the gamepad descriptor, and Linux read it and created a gamepad device.
- `CBMutableDescriptor` is documented to accept only two descriptor types. The Report Reference
  descriptor (`0x2908`) is neither, but creating it did not throw and the service was published.
- CoreBluetooth advertises only a name and service UUIDs, so gamepad appearance (`0x03C4`) cannot
  be advertised. Linux, macOS and Windows paired anyway, and Windows created the gamepad device;
  its controls were not checked on Windows. All of this was before the Xbox identity, which adds
  a second Report characteristic (the output report); iOS has not run it yet.
- iOS publishes its own Device Information service, without a PnP ID, so hosts never see the
  Xbox identity, see [Xbox identity](hosts.md#xbox-identity).
- iOS does not reveal the host name, so the status shows a short identifier instead.

Still to check on an iPhone: every control one at a time, and latency. If iOS refuses the
service, the status pill shows the error.
