#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Multi", l: "chap-multi")

A multi assigns a voice or a performance to 16 instruments. The instruments are numbered 1 to 16 and
follow the MIDI channels: instrument `n` plays the channel `n`. The bulk block `0065MU` occupies 254
bytes and its message 288 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, none, 0x110),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7A],
      bytes(2, fill: l_green)[02 18],
      bytes(10, fill: l_red)[LM  0065MU],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_purple)[mm],
      bytes(48, fill: l_yellow)[… 254 multi bytes …],
      bytes(14, fill: l_yellow)[ ],
      bytes(1, fill: l_gray)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 280]),
    (l_red, [multi identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number 0–15]),
    (l_yellow, [254 multi bytes]),
  ),
  caption: [The multi bulk],
)

The size 280 is written `02 18`: 26 bytes of header content and 254 data bytes.

== The common block

The bytes 0 to 72 are the effect part, shared by the 4 blocks (#cref(<chap-effects>)). The common
block adds the name:

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, 0x50),
      bytes(73, fill: l_yellow)[effect part],
      bytes(7, fill: l_blue)[name],
      bytes(1, fill: l_blue)[ ],
      bytes(13, fill: l_gray)[ ],
      bytes(2, fill: l_gray)[ ],
    ),
    (l_yellow, [effect part, chapter 2]),
    (l_blue, [multi name]),
    (l_gray, [reserved]),
  ),
  caption: [The common block of a multi],
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`73` to `80`], [49–56], [8], [Multi name, 8 ASCII characters], [32–127],
    [`81` to `93`], [N/A], [13], [Reserved], [0],
  ),
  caption: [The bytes after the effect part],
)

The bytefield uses hexadecimal offsets; the table uses decimal offsets. *Param* is the CMD_PARAM
address, not the byte offset.

The multi uses the table `00`. The common parameters use the sub-group `00` and the
addresses 0 to 56. The multi is edited in *Multi* mode only. For instance, this message sets the effect
mode of the common block to serial:

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[00],
      bytes(1, fill: l_red)[00],
      bytes(2, fill: l_purple)[00 01],
      bytes(2, fill: l_purple)[00 01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [CMD_PARAM, device 1]),
    (l_green, [model ID]),
    (l_orange, [multi table]),
    (l_red, [common sub-group]),
    (l_purple, [parameter 1 and value 1]),
  ),
  caption: [The effect mode of the multi],
)

== An instrument

Each instrument occupies 10 bytes. Instrument 1 starts at the bulk offset 94; instrument `i` starts at:

```text
base(i) = 94 + 10 × (i − 1)
```

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`+0`], [0], [2], [Instrument memory bank, source and output switches], [bits 0–1 = bank 1–4, bit 3 = internal or card],
    [`+2`], [1], [2], [Voice number, voice or performance, switch], [0–63],
    [`+4`], [2], [1], [Volume], [0–127],
    [`+5`], [3], [1], [Tune], [−63 to +63],
    [`+6`], [4], [1], [Note shift], [−63 to +63],
    [`+7`], [5], [1], [Pan and pan source], [−31 to +31],
    [`+8`], [6], [1], [Send 1–4, outputs 1–2, voice send switches], [0 = off, 1 = on],
    [`+9`], [7], [1], [Effect send], [0–127],
  ),
  caption: [The 10 bytes of an instrument],
)

The instruments 2 to 16 occupy the bulks 104 to 113, 114 to 123, and so on up to 244 to 253.

An instrument uses its number as the sub-group, from 1 to 16, and an address from 0 to 7.

== The multi edit buffer

The multi edit buffer is `tt` = `7F`, `mm` = `00`. It may differ from the stored multi `00/00` on a
live value: a byte was observed at 64 in the edit buffer against 96 in the stored multi.

#caveat[
  The multi is auto-stored: CMD_PARAM writes the edit buffer, and the edit buffer is saved
  to the selected multi when the play mode is left. Save a CMD_BULK of the multi before editing it, because a
  later mode change overwrites the stored multi.
]

== The 16 instruments and the polyphony

The instruments share the 64 notes of the 2 generation units. Spreading the instruments over waveforms
from both units allows 64 notes; grouping them all on a single unit limits the multi to 32 notes.
