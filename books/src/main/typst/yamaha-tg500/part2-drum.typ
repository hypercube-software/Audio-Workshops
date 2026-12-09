#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Drum voice", l: "chap-drum")

The drum voice is a key map of 49 keys, from MIDI note 36 to 84. Each key holds 1 wave and its
parameters; the common part holds the effect settings and the name. The bulk block `0065DR` occupies
675 bytes and its frame 709 bytes.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[05 3D],
      bytes(10, fill: l_red)[LM  0065DR],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[3F]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [bulk and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 701]),
    (l_red, [drum voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and fixed number 63]),
    (l_yellow, [675 drum bytes]),
  ),
  caption: [The drum voice bulk],
)

The size 701 is written `05 3D`: 26 bytes of header content and 675 data bytes.

== The common block

The bytes 0 to 85 repeat the effect part of a normal voice, then the name and the level of the kit.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*]),
    [`0`], [—], [Reserved],
    [`1`], [1], [Effect mode],
    [`2`], [2], [Effect 1 type],
    [`3`], [3], [Effect 2 type],
    [`4` to `9`], [4–9], [Effect control 1 and 2, limits],
    [`10` to `72`], [10–40], [Effect parameters, levels, mix and LFO, in the slots of #cref(<chap-effects>)],
    [`73` to `80`], [49–56], [Drum name, 8 ASCII characters],
    [`81`], [57], [Wave card bank],
    [`82–83`], [58], [AWM card ID],
    [`84`], [60], [Volume low limit],
    [`85`], [61], [Drum voice total level],
  ),
  caption: [The common block of the drum voice],
)

The unlisted offsets 17 to 32 and 43 to 58 are part of the block and have no parameter change address.
They travel in the bulk and keep their value.

The effect slots are the same as those of the normal voice, and the effect type applies the same
permutation. A drum kit therefore stores its effect parameters exactly like a voice.

== A key

Each key occupies 12 bytes. Key 36 starts at the bulk offset 86; key `k` starts at:

```text
base(k) = 86 + 12 × (k − 36)
```

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [`+0`], [0], [Wave memory bank and reverse switch], [Preset 1, Preset 2, card, internal],
    [`+1` and `+2`], [1], [Wave number], [0–244],
    [`+3` and `+4`], [2], [Volume], [0–127],
    [`+5`], [3], [Fine tune], [−63 to +63],
    [`+6`], [4], [Note shift], [−48 to +36],
    [`+7`], [5], [Pan], [−31 to +31],
    [`+8`], [6], [Send 1–4 and outputs 1–2 switches], [Off or on],
    [`+9`], [7], [Effect send], [0–127],
    [`+10`], [8], [Effect send velocity sensitivity], [−7 to +7],
    [`+11`], [9], [Alternate group and gate-time group], [Group 1–5, short to very long],
  ),
  caption: [The 12 bytes of a key],
)

Keys 37 to 84 follow at the offsets 98 to 673. The byte 674 is reserved.

== The 2 edit buffers

The drum voice has its own edit buffer, addressed by `tt` = `7F` and `mm` = `3F`. It coexists with
the normal-voice buffer:

- Selecting a normal voice (program change 0 to 62) fills the normal-voice buffer.
- Selecting the drum (program change 63) fills the drum buffer.
- A request on `7F/00` still returns the normal voice after the drum is selected.
- A request on `7F/3F` still returns the drum after a normal voice is selected.

The dump returned for a `7F/3F` request carries `7F 00` in the memory type and number fields, like a
normal-voice edit buffer. The name `LM  0065DR` identifies the block. A response filter that requires
`mm` = `3F` rejects the answer of its own request.

== Parameter change

The drum voice uses the table `03`. The common parameters use the sub-group `00` and the addresses 0
to 61; a key uses its MIDI note as the sub-group, from 36 to 84, and an address from 0 to 9.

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
      bytes(1, fill: l_orange)[03],
      bytes(1, fill: l_red)[ss],
      bytes(2, fill: l_purple)[p_msb p_lsb],
      bytes(2, fill: l_purple)[v_msb v_lsb],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change and device number]),
    (l_green, [model ID]),
    (l_orange, [drum voice table]),
    (l_red, [0 common, 36–84 key]),
    (l_purple, [parameter and value]),
  ),
  caption: [A drum voice parameter change],
)

The drum is edited in *Voice* mode, with the drum selected by program change 63. For instance, the
volume of key 36 is set to 100 by `F0 43 10 29 03 24 00 02 00 64 F7`: the sub-group `24` is the MIDI
note 36, written in hexadecimal.
