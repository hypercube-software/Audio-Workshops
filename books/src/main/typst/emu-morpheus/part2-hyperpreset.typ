#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hyperpresets", l: "chap-hyperpreset")

A *hyperpreset* is a stack of presets. It holds 16 zones, each one referencing a preset by number and placing it
on the keyboard with its own level, pan, velocity window and tuning. The preset keeps its own layers and filter;
the hyperpreset only decides where and how it plays.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Word*], [*Words*], [*Content*], [*Bytes*]),
    [`0`], [`12`], [Hyperpreset name, 12 ASCII characters], [`8` to `31`],
    [`12`], [`1`], [Port Mode], [`32`],
    [`13`], [`48`], [Function Generator: 8 segments of 6 words], [`34` to `129`],
    [`61`], [`176`], [16 zones of 11 words], [`130` to `481`],
  ),
  caption: [The 237 words of a hyperpreset],
) <tab-hyper-map>

The message is 484 bytes: the 8-byte header, 474 bytes of words, the checksum and `F7`. The function generator works
like the 2 generators of a preset (#cref(<chap-modulation>)): the 8 segments carry level, time, shape, condition,
value and target.

== The 11 words of a zone

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Field*], [*Role*]),
    [`+0`], [Preset], [Number of the preset the zone plays],
    [`+1`], [Volume], [Level of the zone],
    [`+2`], [Pan], [Position of the zone in the stereo field],
    [`+3`], [Low Key], [Lowest note of the zone],
    [`+4`], [High Key], [Highest note of the zone],
    [`+5`], [Low Velocity], [Lowest velocity of the zone],
    [`+6`], [High Velocity], [Highest velocity of the zone],
    [`+7`], [Velocity Offset], [Shifts the velocity sent to the preset],
    [`+8`], [Xpose], [Transposition of the zone],
    [`+9`], [Coarse Tune], [Coarse tuning of the zone],
    [`+10`], [Fine Tune], [Fine tuning of the zone],
  ),
  caption: [The fields of a hyperpreset zone],
) <tab-hyper-zone>

The *Preset* number uses the same numbering as the protocol:

- `0` to `127` select a RAM preset.
- `128` to `255` select a ROM preset.
- `256` to `383` select a card preset.

A zone whose key range and velocity range overlap another plays with it, so a hyperpreset can layer up to 16
presets on 1 note, or split the keyboard into 16 zones, or mix both.

== Where a hyperpreset lives

The `QHYPER` request takes an index, and the `HYPER` answer carries the 237 words. The index follows the media:

- `0` to `127` address a RAM hyperpreset.
- `128` to `255` address a card hyperpreset.
- `0x0400 + n` asks for the whole bank `n`, 128 hyperpresets in a row.

The UltraProteus ships 128 RAM hyperpresets, of which 20 are empty `-defHyper-` entries. The Morpheus ships 128
RAM hyperpresets, and its 4 ROM cards add presets but no hyperpresets.

#caveat[
  A hyperpreset is a set of references, not a copy. A hyperpreset converted from the Morpheus to the UltraProteus
  keeps the numbers of its zones, so it plays the presets that occupy those numbers on the receiving unit. To move
  a stack, move the presets first, into the same slots, then the hyperpreset.
]
