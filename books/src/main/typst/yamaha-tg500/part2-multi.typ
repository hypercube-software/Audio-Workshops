#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Multi", l: "chap-multi")

A multi assigns a voice or a performance to 16 instruments. The instruments are numbered 1 to 16 and
follow the MIDI channels: instrument `n` plays the channel `n`. The bulk block `0065MU` occupies 254
bytes and its frame 288 bytes.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[02 18],
      bytes(10, fill: l_red)[LM  0065MU],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[00]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [bulk and device number]),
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

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [`0`], [—], [Reserved], [0],
    [`1`], [1], [Effect mode], [Off, serial, parallel],
    [`2`], [2], [Effect 1 type], [0–90],
    [`3`], [3], [Effect 2 type], [0–90],
    [`4` to `9`], [4–9], [Effect control 1 and 2, limits], [—],
    [`13` to `33`], [10–17], [Effect 1 parameters, in the slots of #cref(<chap-effects>)], [0–127],
    [`34–35`], [18–19], [Effect 1 level A and B], [0–100],
    [`39` to `59`], [20–27], [Effect 2 parameters, in the same slots], [0–127],
    [`60–61`], [28–29], [Effect 2 level A and B], [0–100],
    [`62` to `66`], [30–34], [Effect mix, balance and control limits], [0–100],
    [`67` to `69`], [35–37], [Effect LFO wave, speed and delay], [—],
    [`70` to `72`], [38–40], [Effect insert 1B, 2A and 2B], [0–100],
    [`73` to `80`], [49–56], [Multi name, 8 ASCII characters], [32–127],
    [`81` to `93`], [—], [Reserved], [0],
  ),
  caption: [The common block of a multi],
)

The unlisted offsets 17 to 32 and 43 to 58 are part of the block and travel in the bulk. The effect
slots are those of the normal voice, with the same permutation by type.

== An instrument

Each instrument occupies 10 bytes. Instrument 1 starts at the bulk offset 94; instrument `i` starts at:

```text
base(i) = 94 + 10 × (i − 1)
```

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [`+0` and `+1`], [0], [Instrument memory bank, source and output switches], [Bank 1–4, internal, card or preset],
    [`+2` and `+3`], [1], [Voice number, voice or performance, switch], [0–63],
    [`+4`], [2], [Volume], [0–127],
    [`+5`], [3], [Tune], [−63 to +63],
    [`+6`], [4], [Note shift], [−63 to +63],
    [`+7`], [5], [Pan and pan source], [−31 to +31],
    [`+8`], [6], [Send 1–4, outputs 1–2, voice send switches], [Off or on],
    [`+9`], [7], [Effect send], [0–127],
  ),
  caption: [The 10 bytes of an instrument],
)

The instruments 2 to 16 occupy the bulks 104 to 113, 114 to 123, and so on up to 244 to 253.

== Parameter change

The multi uses the table `00`. The common parameters use the sub-group `00` and the addresses 0 to
56; an instrument uses its number as the sub-group, from 1 to 16, and an address from 0 to 7.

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
      bytes(1, fill: l_orange)[00],
      bytes(1, fill: l_red)[ss],
      bytes(2, fill: l_purple)[p_msb p_lsb],
      bytes(2, fill: l_purple)[v_msb v_lsb],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change and device number]),
    (l_green, [model ID]),
    (l_orange, [multi table]),
    (l_red, [0 common, 1–16 instrument]),
    (l_purple, [parameter and value]),
  ),
  caption: [A multi parameter change],
)

The multi is edited in *Multi* mode only. For instance, the effect mode of the common block is set to
serial by `F0 43 10 29 00 00 00 01 00 01 F7`.

#caveat[
  The multi is auto-stored: a parameter change writes the edit buffer, and the edit buffer is saved
  to the selected multi when the play mode is left. Save a multi dump before editing it, because a
  later mode change overwrites the stored multi.
]

== The multi edit buffer

The multi edit buffer is `tt` = `7F`, `mm` = `00`. It may differ from the stored multi `00/00` on a
live value: a byte was observed at 64 in the edit buffer against 96 in the stored multi.

== The 16 instruments and the polyphony

The instruments share the 64 notes of the 2 generation units. Spreading the instruments over A waves
and B waves allows 64 notes; grouping them all on a single unit limits the multi to 32 notes.
