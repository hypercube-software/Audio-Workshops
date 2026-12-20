// =============================================================================
// Reusable GS additions of the Roland SC-88 ([88]).
// Not included by the Yamaha CS1x book.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("GS Additions of the SC-88", l: "chap-gs-sc88")

The SC-88 (1994) adds the following features to the GS v1 baseline. The
parameter tables are tagged `[88]` in the GS specification.

== System and parts

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Address*], [*Size*], [*Parameter*], [*Range or role*]),
    [`00 00 7F`], [`00 00 01`], [System Mode Set], [`00` Mode-1 (32 parts), `01` Mode-2 (2 × 16 parts)],
    [`00 01 00` to `00 01 1F`], [`00 00 01`], [Channel Message Rx Port], [`00` Port A, `01` Port B],
    [`40 01 37`], [`00 00 01`], [Reverb Predelay Time], [`00` to `7F` ms; not in Mode-2],
    [`40 01 40`], [`00 00 01`], [Chorus Send Level to Delay], [`00` to `7F`; not in Mode-2],
    [`40 01 50` to `40 01 5A`], [`00 00 01`], [Delay unit], [Macro, time, ratios, levels, feedback, send to reverb],
    [`40 02 00` to `40 02 03`], [`00 00 01`], [2-band EQ], [Low/high frequency and gain],
    [`40 1x 23`], [`00 00 01`], [Rx. Bank Select], [`00` off / `01` on],
    [`40 1x 24`], [`00 00 01`], [Rx. Bank Select LSB], [`00` off / `01` on],
    [`40 1x 2A` to `40 1x 2B`], [`00 00 02`], [Pitch Fine Tune], [`00 00`–`40 00`–`7F 7F`, −100 to +100 cents],
    [`40 1x 2C`], [`00 00 01`], [Delay Send Level], [`00` to `7F`],
    [`40 4x 00`], [`00 00 01`], [Tone Map Number], [`00` selected, `01` SC-55, `02` SC-88],
    [`40 4x 01`], [`00 00 01`], [Tone Map-0 Number], [`01` SC-55, `02` SC-88],
    [`40 4x 20`], [`00 00 01`], [EQ On/Off], [`00` off / `01` on],
    [`41 m9 rr`], [`00 00 01`], [Drum Delay Send Level], [`00` to `7F`],
  ),
  caption: [The SC-88 additions to the GS map],
)

The SC-88 also widens the relative NRPN and TONE MODIFY ranges to `00` to
`7F` around `40` and the CC1/CC2 controller number range to `00` to `5F`. The
bank select LSB (CC 32) selects the tone map (`00` selected, `01` SC-55, `02`
SC-88).

== User data and bulk

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*Address*], [*Role*]),
    [User Tone Bank], [`20 b0 pp` to `20 bA pp`], [Variations 64 and 65, 128 programs each],
    [User Drum Set], [`21 d0 rr` to `21 dC rr`], [Drum sets 65 and 66],
    [Bulk request], [`0C 00 00`], [Parameter dump request with content selectors],
    [List dumps], [`0C 00 01` to `0C 00 03`], [Instrument, drum set and drum instrument lists],
  ),
  caption: [The SC-88 user data and bulk blocks],
)

The SC-88 packetizes DT1 data in packets of at most 128 bytes with about 40 ms
between packets and about 50 ms after a mode message.
