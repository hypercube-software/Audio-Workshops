#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Additional patch parameters", l: "chap-patch-params")

The Summit adds a group of patch parameters to the Peak format: the tuning table, the dual filter, the audio input and
the FM oscillators. These are patch parameters, not global settings.

== Tuning table

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x160`], [1], [Oscillator tuning table], [`00`], [`00` to `10`; `00` is none],
    [`0x161`], [1], [Unknown], [`00`], [Unknown],
    [`0x162`], [1], [Unknown], [`00`], [Unknown],
  ),
  caption: [The oscillator tuning table],
)

The tuning table selects the tuning applied to the oscillators. The values `0x161` and `0x162` complete the block and
remain unknown.

== Dual filter

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x163`], [1], [Dual filter shape], [`00`], [`00` to `08`; see @sec-filter-shape-dual],
    [`0x164`], [1], [Filter frequency separation], [`40`], [−64 to +63, `40` is 0],
  ),
  caption: [The dual filter parameters],
)

The dual filter shape selects the combination of the 2 filters. The frequency separation moves the second cutoff away
from the first.

== Audio input

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x165`], [1], [Audio input], [`00`], [`00` off, `01` pre-filter, `02` post-filter],
  ),
  caption: [The audio input],
)

The audio input selects whether the external input goes through the filter or bypasses it.

== FM oscillators

The FM block starts at `0x166`. The table gives offsets relative to the start of the block. Each of the 3 oscillator
pairs has a switch and 3 amounts.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`00`], [1], [FM oscillator 3 > 1 switch], [`00`], [`00` Manual, `01` Mod envelope 2, `02` LFO 2],
    [`01`], [1], [FM oscillator 3 > 1 manual amount], [`00`], [`00` to `7F`],
    [`02`], [1], [FM oscillator 3 > 1 mod envelope 2 amount], [`00`], [`00` to `7F`],
    [`03`], [1], [FM oscillator 3 > 1 LFO 2 amount], [`00`], [`00` to `7F`],
    [`04`], [1], [FM oscillator 1 > 2 switch], [`00`], [`00` Manual, `01` Mod envelope 2, `02` LFO 2],
    [`05`], [1], [FM oscillator 1 > 2 manual amount], [`00`], [`00` to `7F`],
    [`06`], [1], [FM oscillator 1 > 2 mod envelope 2 amount], [`00`], [`00` to `7F`],
    [`07`], [1], [FM oscillator 1 > 2 LFO 2 amount], [`00`], [`00` to `7F`],
    [`08`], [1], [FM oscillator 2 > 3 switch], [`00`], [`00` Manual, `01` Mod envelope 2, `02` LFO 2],
    [`09`], [1], [FM oscillator 2 > 3 manual amount], [`00`], [`00` to `7F`],
    [`0A`], [1], [FM oscillator 2 > 3 mod envelope 2 amount], [`00`], [`00` to `7F`],
    [`0B`], [1], [FM oscillator 2 > 3 LFO 2 amount], [`00`], [`00` to `7F`],
  ),
  caption: [The FM oscillator parameters],
)

Each switch selects the source of the modulation: the manual amount, mod envelope 2 or LFO 2. The 3 amounts set the
depth for each source.

The Multi-mode part fields at `0x186` to `0x18A` are described in #cref(<chap-layout>); the Multi name and mode bytes at
`0x18B` to `0x19F` are described in #cref(<chap-multi>). The 94 bytes at `0x1A0` to `0x1FD` are reserved.
