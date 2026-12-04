#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The MPK-261 is a MIDI controller: it has no sound engine. One microcontroller carries the whole instrument, from the key scan to the USB and MIDI ports, and the settings live in its flash memory.

#figure(
  image("assets/mpk261-board-crop.jpg", width: 92%),
  caption: [The main board of the MPK-261#footnote[Photo: MPCstuff, mpcstuff.com.]],
)

The board carries the microcontroller, the USB socket, the 2 MIDI DIN sockets, the 3 pedal jacks and the connectors to the keys, the pads and the panel.

== The microcontroller

- It is an *STM32* with an *ARM Cortex-M3* core (ARMv7-M, Thumb-2, little-endian).
- It runs the operating system from its internal flash, and keeps the working data in its internal RAM.
- It scans the 61 keys, the 16 pads, the 8 knobs, the 8 faders and the 8 switches, and drives the LEDs and the LCD.
- It handles the USB device port and the 5-pin MIDI in and out. The USB link exposes 4 MIDI ports, one per cable.

== The flash memory

The internal flash holds the whole system, in a fixed order:

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Address*], [*Size*], [*Content*]),
    [`0x08000000`], [24 KiB], [Bootloader],
    [`0x08006000`], [about 178 KiB], [Operating system, up to `0x08033FFF`],
    [`0x08034000`], [64 bytes], [Serial number and 20-byte global block],
    [`0x08034040`], [30 × 1 546 bytes], [User presets],
  ),
  caption: [The flash memory of the MPK-261],
)

The 30 user presets sit at `0x08034040 + index × 0x060A`. Each one is 1 546 bytes in flash memory. The 20-byte global block sits at `0x08034014`; the operating system reloads it at power-on, which is why a `QGLOB` request answers with the stored values after a boot.

== The firmware

The OS image is 181 988 bytes and covers `0x08006000` to `0x08033FFF`. The bootloader occupies the first 24 KiB and is not part of the update image.

- The update package contains one SysEx frame with an Intel HEX payload: `F0 47 00 24 70 <HEX> F7`.
- The payload gives the OS image, not the bootloader.
- The update mode is entered on the unit, or by the `UPDATE` command. @chap-firmware describes the frames that must never be sent.

The MIDI and memory chapters use the addresses of this flash memory and of the 2 edit buffers; they do not depend on the board.
