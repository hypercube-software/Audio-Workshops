#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Animate", l: "chap-animate")

The animate block starts at `0xF7`. The 2 hold fields occupy the block; the envelope times were added with firmware
2.0 and live at `0x17C` to `0x17F`.

== Holds

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`00`], [1], [Animate 1 hold], [`00`], [`00` off, `01` to `7F` on],
    [`01`], [1], [Animate 2 hold], [`00`], [`00` off, `01` to `7F` on],
  ),
  caption: [The animate holds],
)

The 2 animate buttons each carry a hold value. The hold value is a switch stored as a 7-bit value: `00` is off and any
other value is on.

== Envelope times

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x17C`], [1], [Animate 1 attack], [`00`], [`00` to `7F`],
    [`0x17D`], [1], [Animate 1 release], [`00`], [`00` to `7F`],
    [`0x17E`], [1], [Animate 2 attack], [`00`], [`00` to `7F`],
    [`0x17F`], [1], [Animate 2 release], [`00`], [`00` to `7F`],
  ),
  caption: [The animate envelope times],
)

The 4 envelope times are firmware 2.0 fields. They live outside the animate block, so the table gives their absolute
patch offsets.
