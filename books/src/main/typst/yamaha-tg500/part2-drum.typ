#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Drum voice", l: "chap-drum")

The drum voice is a key map of 49 keys, from MIDI note 36 to 84. Each key holds 1 waveform and its
parameters; the common part holds the effect settings and the name. The bulk block `0065DR` occupies
675 bytes and its message 709 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, none, 0x2C0),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7A],
      bytes(2, fill: l_green)[05 3D],
      bytes(10, fill: l_red)[LM  0065DR],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[tt],
      bytes(1, fill: l_purple)[3F],
      bytes(6, fill: l_yellow)[86 common bytes],
      bytes(42, fill: l_green)[49 keys × 12 bytes],
      bytes(2, fill: l_green)[ ],
      bytes(1, fill: l_gray)[—],
      bytes(1, fill: l_gray)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(11)[ ],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 701]),
    (l_red, [drum voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and fixed number 63]),
    (l_yellow, [common block, 86 bytes]),
    (l_green, [49 keys, 12 bytes each]),
  ),
  caption: [The drum voice bulk],
)

The size 701 is written `05 3D`: 26 bytes of header content and 675 data bytes. The 675 data
bytes are the 86-byte common block, the 49 keys of 12 bytes (588 bytes) and 1 reserved byte.

== The common block

The bytes 0 to 72 are the effect part, shared by the 4 blocks (#cref(<chap-effects>)). The common
block adds the name and the level of the kit:

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, 0x50),
      bytes(73, fill: l_yellow)[effect part],
      bytes(7, fill: l_blue)[name],
      bytes(1, fill: l_blue)[ ],
      bytes(1, fill: l_green)[bnk],
      bytes(2, fill: l_green)[AWM ID],
      bytes(1, fill: l_orange)[vol],
      bytes(1, fill: l_orange)[lvl],
      bytes(10, fill: l_gray)[ ],
    ),
    (l_yellow, [effect part, chapter 2]),
    (l_blue, [drum name]),
    (l_green, [wave card bank and AWM card ID]),
    (l_orange, [volume low limit and drum voice total level]),
    (l_gray, [reserved]),
  ),
  caption: [The common block of the drum voice],
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`73` to `80`], [49–56], [8], [Drum name, 8 ASCII characters], [32–127],
    [`81`], [57], [1], [Wave card bank], [1–2],
    [`82`–`83`], [58], [2], [AWM card ID], [0–16383],
    [`84`], [60], [1], [Volume low limit], [0–127],
    [`85`], [61], [1], [Drum voice total level], [0–127],
  ),
  caption: [The bytes after the effect part],
)

The bytefield uses hexadecimal offsets; the table uses decimal offsets. *Param* is the CMD_PARAM
address, not the byte offset.

The drum voice uses the table `03`. The common parameters use the sub-group `00` and the
addresses 0 to 61.

== A key

Each key occupies 12 bytes. Key 36 starts at the bulk offset 86; key `k` starts at:

```text
base(k) = 86 + 12 × (k − 36)
```

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`+0`], [0], [1], [Wave memory bank and reverse switch], [0 = Preset 1, 1 = Preset 2, 2 = card, 3 = internal],
    [`+1`], [1], [2], [Wave number], [0–244],
    [`+3`], [2], [2], [Volume], [0–127],
    [`+5`], [3], [1], [Fine tune], [−63 to +63],
    [`+6`], [4], [1], [Note shift], [−48 to +36],
    [`+7`], [5], [1], [Pan], [−31 to +31],
    [`+8`], [6], [1], [Send 1–4 and outputs 1–2 switches], [0 = off, 1 = on],
    [`+9`], [7], [1], [Effect send], [0–127],
    [`+10`], [8], [1], [Effect send velocity sensitivity], [−7 to +7],
    [`+11`], [9], [1], [Alternate group and gate-time group], [Group 1–5, short to very long],
  ),
  caption: [The 12 bytes of a key],
)

Keys 37 to 84 follow at the offsets 98 to 673. The byte 674 is reserved.

A key uses its MIDI note as the sub-group, from 36 to 84, and an address from 0 to 9. For
instance, the volume of key 36 is set to 100 by `F0 43 10 29 03 24 00 02 00 64 F7`: the
sub-group `24` is the MIDI note 36, written in hexadecimal.

== The 2 edit buffers

The drum voice has its own edit buffer, addressed by `tt` = `7F` and `mm` = `3F`. It coexists with
the voice buffer:

- Selecting a voice (program change 0 to 62) fills the voice buffer.
- Selecting the drum (program change 63) fills the drum buffer.
- CMD_REQUEST on `7F/00` still returns the voice after the drum is selected.
- CMD_REQUEST on `7F/3F` still returns the drum after a voice is selected.

The CMD_BULK returned for a `7F/3F` CMD_REQUEST carries `7F 00` in the memory type and number fields, like a
voice edit buffer. The name `LM  0065DR` identifies the block. A response filter that requires
`mm` = `3F` rejects the answer of its own CMD_REQUEST.
