// =============================================================================
// Reusable GS additions of the Roland SC-88Pro ([Pro]).
// Not included by the Yamaha CS1x book.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("GS Additions of the SC-88Pro", l: "chap-gs-sc88pro")

The SC-88Pro (1996) adds the following features to the SC-88 additions. The
parameter tables are tagged `[Pro]` in the GS specification.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Address*], [*Size*], [*Parameter*], [*Range or role*]),
    [`40 03 00` to `40 03 1F`], [`varies`], [Insertion EFX], [EFX type, 20 parameters, sends, control sources and EQ switch],
    [`40 4x 00`], [`00 00 01`], [Tone Map Number], [Adds `03` Native Map],
    [`40 4x 01`], [`00 00 01`], [Tone Map-0 Number], [Adds `03` Native Map],
    [`40 4x 21`], [`00 00 01`], [Output Assign], [`00` OUTPUT-1, `01` OUTPUT-2, `02` OUTPUT-2L, `03` OUTPUT-2R],
    [`40 4x 22`], [`00 00 01`], [Part EFX Assign], [`00` bypass, `01` EFX],
    [`22 00 pp` to `22 16 pp`], [`varies`], [User EFX], [64 user insertion effects],
    [`23 pp 00` to `23 pp 5F`], [`varies`], [User Patch Common], [16 user patches],
    [`24 pp xx` to `27 pp xx`], [`varies`], [User Patch Part], [2 user patch parts],
    [`0C 00 04`], [`00 00 00`], [Insertion effect list dump request], [20-byte records],
    [`0C 00 05`], [`00 00 00`], [Preset patch list dump request], [20-byte records],
  ),
  caption: [The SC-88Pro additions to the GS map],
)

The SC-88Pro also defines an Identity Request and Identity Reply for GS
devices (`F0 7E <dev> 06 01 F7` and `F0 7E <dev> 06 02 41 42 00 dd dd ss ss ss
ss F7`). Its bulk dump request `0C 00 00` accepts the size selectors `00 03 00`
for User EFX and `00 04 00` for User Patch, and its preset and user lists use
20-byte records.
