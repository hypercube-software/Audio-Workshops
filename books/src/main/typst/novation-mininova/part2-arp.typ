#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Arpeggiator and clock", l: "chap-arp")

The arpeggiator occupies block offsets `0x130` to `0x139`. The clock tempo is a 14-bit pair at block offsets `0x1B2` and `0x1B3`.

== Arpeggiator

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x130`], [`0x13D`], [1], [Arpeggiator flags], [0], [0 to 1 each],
    [`0x131`], [`0x13E`], [1], [Octaves], [1], [1 to 8],
    [`0x132`], [`0x13F`], [1], [Rate Sync], [0], [0 to 18],
    [`0x133`], [`0x140`], [1], [Gate], [0], [1 to 127],
    [`0x134`], [`0x141`], [1], [Mode], [0], [0 to 6],
    [`0x135`], [`0x142`], [1], [Pattern], [0], [0 to 32],
    ..unmapped-row("0x136", "0x143", 1),
    [`0x137`], [`0x144`], [1], [Swing], [0], [1 to 99],
    [`0x138`], [`0x145`], [1], [Arpeggiator length and step 1], [0], [Length 2 to 8, Step 1 0 to 1],
    [`0x139`], [`0x146`], [1], [Arpeggiator steps 2 to 8], [0], [0 to 1 each],
  ),
  caption: [The arpeggiator],
)

The byte at block `0x130` holds the flags of @fig-arp-flags. *Rate Sync* follows the 19-entry arpeggiator list of @sec-sync-values. *Mode* selects 1 of 7 patterns:

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(5, fill: l_gray)[—],
      bits(1, fill: l_orange)[Latch],
      bits(1, fill: l_gray)[—],
      bits(1, fill: l_green)[On],
    ),
    (l_gray, [unused]),
    (l_orange, [Key Latch]),
    (l_green, [On]),
  ),
  caption: [The arpeggiator flags byte],
) <fig-arp-flags>

#figure(
  kfigure(
    ptable(
      columns: (auto, auto, 1fr),
      head([*Code*], [*Mode*], [*Sequence*]),
      [`0`], [Up], [Lowest to highest note],
      [`1`], [Down], [Highest to lowest note],
      [`2`], [UpDown], [Ascending then descending],
      [`3`], [UpDown2], [As UpDown, the lowest and highest notes played twice],
      [`4`], [Played], [Order in which the notes were played],
      [`5`], [Random], [Random sequence of the held notes],
      [`6`], [Chord], [All held notes played together],
    ),
    caption: [The arpeggiator modes],
  ),
)

*Pattern* implements values `0` to `18`. The *Length* and *Step 1* fields share the byte at block `0x138` (@fig-arp-length-step), and *Steps 2 to 8* occupy the byte at block `0x139` (@fig-arp-steps).

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(2, fill: l_gray)[—],
      bits(1, fill: l_orange)[S1],
      bits(1, fill: l_gray)[—],
      bits(3, fill: l_blue)[Length],
      bits(1, fill: l_gray)[—],
    ),
    (l_gray, [unused]),
    (l_orange, [Step 1 on or off]),
    (l_blue, [Length, 2 to 8 with bias +1]),
  ),
  caption: [The arpeggiator Length and Step 1 byte],
) <fig-arp-length-step>

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[—],
      bits(1, fill: l_orange)[S8],
      bits(1, fill: l_orange)[S7],
      bits(1, fill: l_orange)[S6],
      bits(1, fill: l_orange)[S5],
      bits(1, fill: l_orange)[S4],
      bits(1, fill: l_orange)[S3],
      bits(1, fill: l_orange)[S2],
    ),
    (l_gray, [unused]),
    (l_orange, [Steps 2 to 8, each on or off]),
  ),
  caption: [The arpeggiator Step 2 to Step 8 byte],
) <fig-arp-steps>

== Clock

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x1B2`], [`0x1BF`], [2], [Clock BPM], [0], [40 to 250],
    ..unmapped-row("0x1B4", "0x1C1", 2),
  ),
  caption: [The clock tempo],
)

The *Clock BPM* field is a 14-bit big-endian pair: `(b[0x1B2] << 7) | b[0x1B3]`. #cref(<chap-encodings>) gives the encoding.
