#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Arpeggiator", l: "chap-arp")

The clock and the arpeggiator form a block at `0xEB`. The tables use offsets relative to the start of the block;
the arp chance field, added with firmware 2.0, keeps its absolute offset.

== Clock

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`00`], [2], [Clock rate], [`3C 00`], [8-bit value; 40 to 240 BPM, `3C 00` is 120 BPM],
  ),
  caption: [The internal clock],
)

The clock rate is an 8-bit value: `3C 00` decodes to 120. The arpeggiator and the synced effects follow that rate when
their source is the internal clock. The clock source itself is a global setting; see #cref(<chap-settings>).

== Arpeggiator

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`02`], [1], [Arp sync rate], [`03`], [`00` to `12`; see @sec-arp-sync],
    [`03`], [1], [Arp type], [`00`],
      [`00` Up, `01` Down, `02` Up-Down 1, `03` Up-Down 2, `04` Played, `05` Random, `06` Chord, `07` Chord 2],
    [`04`], [1], [Arp rhythm], [`00`], [`00` to `20`; 1 to 33],
    [`05`], [1], [Arp octave], [`00`], [`00` to `06`; 1 to 7 octaves],
    [`06`], [1], [Arp gate], [`40`], [`00` to `7F`; the gate length],
    [`07`], [1], [Arp swing], [`32`], [`14` to `50`; 20 to 80],
    [`08`], [1], [Arp on], [`00`], [`00` off, `01` on],
    [`09`], [1], [Key latch], [`00`], [`00` off, `01` on],
    [`0A`], [1], [Arp key sync], [`00`], [`00` off, `01` on],
    [`0B`], [1], [Arp velocity mode], [`00`], [`00` Rhythm, `01` Played],
  ),
  caption: [The arpeggiator],
)

The arpeggiator type `07` is *Chord 2*, a firmware 2.0 value. It works with the arp chance field on a per-note basis:
the *Chord* mode applies the chance to the whole chord, while *Chord 2* applies it to each note of the chord.

The arp rhythm field is stored 1 less than the display value: `00` is the first of the 33 rhythms.

== Arp chance

The arp chance field was added with firmware 2.0. It lives after the modulation matrix, outside the clock and
arpeggiator block, so the table gives its absolute patch offset.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x17B`], [1], [Arp chance], [`64`], [`0A` to `64`; 10 to 100 %],
  ),
  caption: [The arp chance field],
)

The arp chance field is stored as a percentage, from `0A` (10 %) to `64` (100 %).
