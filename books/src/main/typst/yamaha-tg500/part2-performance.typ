#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Performance", l: "chap-performance")

A performance stacks 4 voices, called *layers*. It holds the effect settings of the group, the layer
selection and the offsets applied to each layer. Its bulk block `0065PF` occupies 256 bytes and its
frame 290 bytes.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[02 1A],
      bytes(10, fill: l_red)[LM  0065PF],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [bulk and device number]),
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

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [`0`], [—], [Reserved], [0],
    [`1`], [1], [Effect mode], [Off, serial, parallel],
    [`2`], [2], [Effect 1 type], [0–90],
    [`3`], [3], [Effect 2 type], [0–90],
    [`4` to `9`], [4–9], [Effect control 1 and 2, limits], [—],
    [`10` to `40`], [10–40], [Effect parameters, levels, mix and LFO], [See #cref(<chap-effects>)],
    [`49` to `56`], [49–56], [Performance name, 8 ASCII characters], [32–127],
    [`59`], [59], [Performance total level], [0–127],
  ),
  caption: [The common block of a performance],
)

The effect slots are those of the normal voice, with the same permutation by type. The unlisted
offsets 17 to 32 and 43 to 58 are part of the block and have no parameter change address.

== A layer

Each layer occupies 43 bytes. Layer 1 starts at the bulk offset 84; layer `l` starts at:

```text
base(l) = 84 + 43 × (l − 1)
```

The parameter addresses are the same for the 4 layers (`p` = 0 to 25), and the sub-group `s` selects
the layer.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [`+0` and `+1`], [0], [Layer memory bank and source], [Bank 1–4, internal, card or preset],
    [`+2` and `+3`], [1], [Layer voice number and switch], [0–62, off or on],
    [`+4`], [2], [Layer volume], [0–127],
    [`+5`], [3], [Detune and modulation control switches], [−7 to +7],
    [`+6`], [4], [Note shift], [−63 to +63],
    [`+7`], [5], [Pan], [−31 to +31],
    [`+8`], [6], [Send 1–4 and outputs 1–2 switches], [Off or on],
    [`+9`], [7], [Effect send], [0–127],
    [`+10` and `+11`], [8], [Effect send sensitivity and scaling], [−7 to +7],
    [`+12`], [9], [Note limit low], [C-2 to G8],
    [`+13`], [10], [Note limit high], [C-2 to G8],
    [`+14`], [11], [Velocity limit low], [1–127],
    [`+15`], [12], [Velocity limit high], [1–127],
    [`+16` and `+17`], [13], [AEG R1 offset], [−63 to +63],
    [`+18` and `+19`], [14], [AEG D1R offset], [−63 to +63],
    [`+20` and `+21`], [15], [AEG D2R offset], [−63 to +63],
    [`+22` and `+23`], [16], [AEG release rate offset], [−63 to +63],
    [`+24` and `+25`], [17], [AEG velocity sensitivity], [−14 to +14],
    [`+26` and `+27`], [18], [Filter cutoff offset], [−127 to +127],
    [`+28` and `+29`], [19], [Filter velocity sensitivity], [−127 to +127],
    [`+30` and `+31`], [20], [Filter resonance offset], [−99 to +99],
    [`+32` and `+33`], [21], [LFO speed offset], [−99 to +99],
    [`+34` and `+35`], [22], [LFO depth offset], [−99 to +99],
    [`+36` and `+37`], [23], [After touch use and MIDI Control 1 use], [Off, A, B, C, D],
    [`+38` and `+39`], [24], [MIDI Control 2 use, pitch EG and sustain switches], [Off, A, B, C, D],
    [`+40` and `+41`], [25], [Fixed mode note and frequency fix switch], [C-2 to G8],
    [`+42`], [—], [Reserved], [0],
  ),
  caption: [The 43 bytes of a layer],
)

The 4 layers occupy the bulks 84 to 126, 127 to 169, 170 to 212 and 213 to 255.

== Parameter change

The performance uses the table `01`. The common parameters use the sub-group `00` and the addresses 0
to 59; a layer uses its number as the sub-group, from 1 to 4, and an address from 0 to 25.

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
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[01],
      bytes(1, fill: l_red)[ss],
      bytes(2, fill: l_purple)[p_msb p_lsb],
      bytes(2, fill: l_purple)[v_msb v_lsb],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change and device number]),
    (l_green, [model ID]),
    (l_orange, [performance table]),
    (l_red, [0 common, 1–4 layer]),
    (l_purple, [parameter and value]),
  ),
  caption: [A performance parameter change],
)

The performance is edited in *Performance* mode. For instance, the volume of layer 1 is set to 100 by
`F0 43 10 29 01 01 00 02 00 64 F7`.

== The layers and the polyphony

The layers select 4 voices. The performance reaches 64 notes only when the layers use waves from both
generation units. A performance whose layers all use waves of the same unit stays at 32 notes.
