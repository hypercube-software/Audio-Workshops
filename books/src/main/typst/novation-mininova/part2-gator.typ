#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Gator", l: "chap-gator")

The *Gator* is a 32-step sequencer that modulates the level of the signal in 8 levels. It occupies a control block at `0x123` to `0x129` and a level block of 16 bytes at `0x1B6` to `0x1C5`. The byte at `0x126` is unmapped.

== Controls

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x123`], [`0x130`], [1], [Gator flags], [0], [0 to 1 each],
    [`0x124`], [`0x131`], [1], [Rate Sync], [0], [0 to 35],
    [`0x125`], [`0x132`], [1], [Mode], [0], [0 to 5],
    ..unmapped-row("0x126", "0x133", 1),
    [`0x127`], [`0x134`], [1], [Edge Slew], [0], [0 to 127],
    [`0x128`], [`0x135`], [1], [Hold], [0], [0 to 127],
    [`0x129`], [`0x136`], [1], [LR Delay], [-64], [-64 to 63],
  ),
  caption: [The Gator controls],
)

The byte at block `0x123` holds the 3 flags of @fig-gator-flags. *Rate Sync* follows @sec-sync-values. *Mode* selects 1 of 6 sequences:

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(5, fill: l_gray)[—],
      bits(1, fill: l_orange)[Latch],
      bits(1, fill: l_blue)[Sync],
      bits(1, fill: l_green)[On],
    ),
    (l_gray, [unused]),
    (l_orange, [Key Latch]),
    (l_blue, [Key Sync]),
    (l_green, [On]),
  ),
  caption: [The Gator flags byte],
) <fig-gator-flags>

#figure(
  kfigure(
    ptable(
      columns: (auto, auto, 1fr),
      head([*Code*], [*Mode*], [*Sequence*]),
      [`0`], [Mono 16], [16-note mono sequence, `{A}`],
      [`1`], [Mono Alternate 1], [32-note mono sequence, `{AB}`],
      [`2`], [Mono Alternate 2], [2 × 16-note sequences, `{AABB}`],
      [`3`], [Stereo 16], [2 × 16-note sequences simultaneously, `{A}` left, `{B}` right],
      [`4`], [Stereo Alternate 1], [2 × 16-note sequences, `{A}` left, `{B}` right, `{A}` right, `{B}` left],
      [`5`], [Stereo Alternate 2], [As Stereo Alternate 1, each sequence pair repeated],
    ),
    caption: [The Gator modes],
  ),
)

== The 32 levels

2 levels share a byte (@fig-gator-level-byte).

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(2, fill: l_gray)[-],
      bits(3, fill: l_blue)[Even],
      bits(3, fill: l_orange)[Odd],
    ),
    (l_gray, [unused]),
    (l_blue, [Even step level, 0 to 7]),
    (l_orange, [Odd step level, 0 to 7]),
  ),
  caption: [A Gator level byte],
) <fig-gator-level-byte>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x1B6`], [`0x1C3`], [16], [Gator step levels], [0], [0 to 7 each],
  ),
  caption: [The 32 Gator step levels],
)

A level of 0 mutes the step and 7 lets it through at full level.
