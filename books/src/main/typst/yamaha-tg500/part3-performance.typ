#import "../common/settings.typ": *
#import "lib.typ": *

#part("Performance and multi")

#chapter("Performance", l: "chap-performance")

A performance stacks 4 voices, called *layers*. It holds the effect settings of the group, the layer
selection and the offsets applied to each layer. Its bulk block `0065PF` occupies 256 bytes and its
message 290 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, none, 0x120),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7A],
      bytes(2, fill: l_green)[02 1A],
      bytes(10, fill: l_red)[LM  0065PF],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[tt],
      bytes(1, fill: l_purple)[mm],
      bytes(48, fill: l_yellow)[… 256 performance bytes …],
      bytes(1, fill: l_gray)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(14)[ ],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 282]),
    (l_red, [performance identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
    (l_yellow, [256 performance bytes]),
  ),
  caption: [The performance bulk],
)

The size 282 is written `02 1A`: 26 bytes of header content and 256 data bytes.

== The common block

The bytes 0 to 72 are the effect part, shared by the 4 blocks (#cref(<chap-effects>)). The common
block adds the name and the total level:

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, 0x50),
      bytes(73, fill: l_yellow)[effect part],
      bytes(7, fill: l_blue)[name],
      bytes(1, fill: l_blue)[ ],
      bytes(2, fill: l_gray)[ ],
      bytes(1, fill: l_orange)[lvl],
      bytes(12, fill: l_gray)[ ],
    ),
    (l_yellow, [effect part, chapter 2]),
    (l_blue, [performance name]),
    (l_orange, [performance total level]),
    (l_gray, [reserved]),
  ),
  caption: [The common block of a performance],
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`73` to `80`], [49–56], [8], [Performance name, 8 ASCII characters], [32–127],
    [`81`–`82`], [N/A], [2], [Reserved], [0],
    [`83`], [59], [1], [Performance total level], [0–127],
  ),
  caption: [The bytes after the effect part],
)

The bytefield uses hexadecimal offsets; the table uses decimal offsets. *Param* is the CMD_PARAM
address, not the byte offset.

The performance uses the table `01`. The common parameters use the sub-group `00` and the
addresses 0 to 59.

== A layer

Each layer occupies 43 bytes. Layer 1 starts at the bulk offset 84; layer `l` starts at:

```text
base(l) = 84 + 43 × (l − 1)
```

The parameter addresses are the same for the 4 layers (`p` = 0 to 25), and the sub-group `s` selects
the layer.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`+0`], [0], [2], [Layer memory bank and source], [bits 0–1 = bank 1–4, bit 3 = internal or card],
    [`+2`], [1], [2], [Layer voice number and switch], [0–62, bit 7 = 0 off, 1 on],
    [`+4`], [2], [1], [Layer volume], [0–127],
    [`+5`], [3], [1], [Detune and modulation control switches], [−7 to +7],
    [`+6`], [4], [1], [Note shift], [−63 to +63],
    [`+7`], [5], [1], [Pan], [−31 to +31],
    [`+8`], [6], [1], [Send 1–4 and outputs 1–2 switches], [0 = off, 1 = on],
    [`+9`], [7], [1], [Effect send], [0–127],
    [`+10`], [8], [2], [Effect send sensitivity and scaling], [−7 to +7],
    [`+12`], [9], [1], [Note limit low], [C-2 to G8],
    [`+13`], [10], [1], [Note limit high], [C-2 to G8],
    [`+14`], [11], [1], [Velocity limit low], [1–127],
    [`+15`], [12], [1], [Velocity limit high], [1–127],
    [`+16`], [13], [2], [AEG R1 offset], [−63 to +63],
    [`+18`], [14], [2], [AEG D1R offset], [−63 to +63],
    [`+20`], [15], [2], [AEG D2R offset], [−63 to +63],
    [`+22`], [16], [2], [AEG release rate offset], [−63 to +63],
    [`+24`], [17], [2], [AEG velocity sensitivity], [−14 to +14],
    [`+26`], [18], [2], [Filter cutoff offset], [−127 to +127],
    [`+28`], [19], [2], [Filter velocity sensitivity], [−127 to +127],
    [`+30`], [20], [2], [Filter resonance offset], [−99 to +99],
    [`+32`], [21], [2], [LFO speed offset], [−99 to +99],
    [`+34`], [22], [2], [LFO depth offset], [−99 to +99],
    [`+36`], [23], [2], [After touch use and MIDI Control 1 use], [0 = off, 1 = A, 2 = B, 3 = C, 4 = D],
    [`+38`], [24], [2], [MIDI Control 2 use, pitch EG and sustain switches], [0 = off, 1 = A, 2 = B, 3 = C, 4 = D],
    [`+40`], [25], [2], [Fixed mode note and frequency fix switch], [C-2 to G8],
    [`+42`], [N/A], [1], [Reserved], [0],
  ),
  caption: [The 43 bytes of a layer],
)

The 4 layers occupy the bulks 84 to 126, 127 to 169, 170 to 212 and 213 to 255.

A layer uses its number as the sub-group, from 1 to 4, and an address from 0 to 25. The
performance is edited in *Performance* mode. For instance, the volume of layer 1 is set to 100
by `F0 43 10 29 01 01 00 02 00 64 F7`.

== The layers and the polyphony

The layers select 4 voices. The performance reaches 64 notes only when the layers use waveforms from both
generation units. A performance whose layers all use waveforms of the same unit stays at 32 notes.
