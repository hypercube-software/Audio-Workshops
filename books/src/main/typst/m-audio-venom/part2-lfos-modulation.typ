#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("LFOs and the modulation matrix", l: "chap-lfos-modulation")

The 3 LFOs and the 16 modulation routes animate the sound. The region covers the parameter offsets
`0x0025` to `0x0063`, dump `38` to `100`.

== The 3 LFOs

Each LFO has a waveform, a rate, a delay, an attack and a start phase.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 25`], [38], [`Lfo [LFO1].Waveform`], [0-7],
    [`00 26`], [39], [`Lfo [LFO1].Rate`], [0-123],
    [`00 27`], [40], [`Lfo [LFO1].Delay`], [0-127],
    [`00 28`], [41], [`Lfo [LFO1].Attack`], [0-127],
    [`00 29`], [42], [`Lfo [LFO1].StartPhase`], [0-127],
    [`00 2A`], [43], [`Lfo [LFO2].Waveform`], [0-7],
    [`00 2B`], [44], [`Lfo [LFO2].Rate`], [0-123],
    [`00 2C`], [45], [`Lfo [LFO2].Delay`], [0-127],
    [`00 2D`], [46], [`Lfo [LFO2].Attack`], [0-127],
    [`00 2E`], [47], [`Lfo [LFO2].StartPhase`], [0-127],
    [`00 2F`], [48], [`Lfo [LFO3].Waveform`], [0-7],
    [`00 30`], [49], [`Lfo [LFO3].Rate`], [0-123],
    [`00 31`], [50], [`Lfo [LFO3].Delay`], [0-127],
    [`00 32`], [51], [`Lfo [LFO3].Attack`], [0-127],
    [`00 33`], [52], [`Lfo [LFO3].StartPhase`], [0-127],
  ),
  caption: [The 3 LFOs],
)

`Lfo [LFO1]` starts at offset `0x0025`, `Lfo [LFO2]` at `0x002A` and `Lfo [LFO3]` at `0x002F`.
Each group has the same 5 fields:

- `Waveform` selects the shape, from `0` to `7`.
- `Rate` sets the speed, from `0` to `123`.
- `Delay` sets the time before the LFO starts.
- `Attack` sets the time for the LFO to reach its full depth.
- `StartPhase` sets the phase at the start of the note.

The LFOs are modulation sources. The modulation matrix chooses which parameter each one moves.

== The 16 modulation routes

A route connects 1 source to 1 destination with a scaling amount. The instrument holds 16 routes.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 34`], [53], [`ModRoute [MOD1].Source`], [0-30],
    [`00 35`], [56], [`ModRoute [MOD2].Source`], [0-30],
    [`00 36`], [59], [`ModRoute [MOD3].Source`], [0-30],
    [`00 37`], [62], [`ModRoute [MOD4].Source`], [0-30],
    [`00 38`], [65], [`ModRoute [MOD5].Source`], [0-30],
    [`00 39`], [68], [`ModRoute [MOD6].Source`], [0-30],
    [`00 3A`], [71], [`ModRoute [MOD7].Source`], [0-30],
    [`00 3B`], [74], [`ModRoute [MOD8].Source`], [0-30],
    [`00 3C`], [77], [`ModRoute [MOD9].Source`], [0-30],
    [`00 3D`], [80], [`ModRoute [MOD10].Source`], [0-30],
    [`00 3E`], [83], [`ModRoute [MOD11].Source`], [0-30],
    [`00 3F`], [86], [`ModRoute [MOD12].Source`], [0-30],
    [`00 40`], [89], [`ModRoute [MOD13].Source`], [0-30],
    [`00 41`], [92], [`ModRoute [MOD14].Source`], [0-30],
    [`00 42`], [95], [`ModRoute [MOD15].Source`], [0-30],
    [`00 43`], [98], [`ModRoute [MOD16].Source`], [0-30],
  ),
  caption: [The source of each modulation route],
)

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 44`], [54], [`ModRoute [MOD1].Destination`], [0-79],
    [`00 45`], [57], [`ModRoute [MOD2].Destination`], [0-79],
    [`00 46`], [60], [`ModRoute [MOD3].Destination`], [0-79],
    [`00 47`], [63], [`ModRoute [MOD4].Destination`], [0-79],
    [`00 48`], [66], [`ModRoute [MOD5].Destination`], [0-79],
    [`00 49`], [69], [`ModRoute [MOD6].Destination`], [0-79],
    [`00 4A`], [72], [`ModRoute [MOD7].Destination`], [0-79],
    [`00 4B`], [75], [`ModRoute [MOD8].Destination`], [0-79],
    [`00 4C`], [78], [`ModRoute [MOD9].Destination`], [0-79],
    [`00 4D`], [81], [`ModRoute [MOD10].Destination`], [0-79],
    [`00 4E`], [84], [`ModRoute [MOD11].Destination`], [0-79],
    [`00 4F`], [87], [`ModRoute [MOD12].Destination`], [0-79],
    [`00 50`], [90], [`ModRoute [MOD13].Destination`], [0-79],
    [`00 51`], [93], [`ModRoute [MOD14].Destination`], [0-79],
    [`00 52`], [96], [`ModRoute [MOD15].Destination`], [0-79],
    [`00 53`], [99], [`ModRoute [MOD16].Destination`], [0-79],
  ),
  caption: [The destination of each modulation route],
)

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 54`], [55], [`ModRoute [MOD1].Scaling`], [0-127],
    [`00 55`], [58], [`ModRoute [MOD2].Scaling`], [0-127],
    [`00 56`], [61], [`ModRoute [MOD3].Scaling`], [0-127],
    [`00 57`], [64], [`ModRoute [MOD4].Scaling`], [0-127],
    [`00 58`], [67], [`ModRoute [MOD5].Scaling`], [0-127],
    [`00 59`], [70], [`ModRoute [MOD6].Scaling`], [0-127],
    [`00 5A`], [73], [`ModRoute [MOD7].Scaling`], [0-127],
    [`00 5B`], [76], [`ModRoute [MOD8].Scaling`], [0-127],
    [`00 5C`], [79], [`ModRoute [MOD9].Scaling`], [0-127],
    [`00 5D`], [82], [`ModRoute [MOD10].Scaling`], [0-127],
    [`00 5E`], [85], [`ModRoute [MOD11].Scaling`], [0-127],
    [`00 5F`], [88], [`ModRoute [MOD12].Scaling`], [0-127],
    [`00 60`], [91], [`ModRoute [MOD13].Scaling`], [0-127],
    [`00 61`], [94], [`ModRoute [MOD14].Scaling`], [0-127],
    [`00 62`], [97], [`ModRoute [MOD15].Scaling`], [0-127],
    [`00 63`], [100], [`ModRoute [MOD16].Scaling`], [0-127],
  ),
  caption: [The scaling of each modulation route],
)

The source is a value from `0` to `30` and the destination a value from `0` to `79`. The scaling is
a value from `0` to `127`. The specification gives the range of the 3 fields; the list of source and
destination names belongs to the instrument.

#caveat[
  *The source and destination codes are not enumerated.* The tables give the encoded range of each
  field. A host that displays a name for a source or a destination takes that name from the
  instrument, not from this guide.
]

== The dump order of the matrix

The 48 fields of the matrix occupy 3 blocks in the parameter offset space: the 16 sources, then the
16 destinations, then the 16 scalings. The block stores them by route instead: the source,
destination and scaling of route 1, then those of route 2, and so on.

The dump column gives the exact position. For route 1, the source is at dump `53`, the destination
at dump `54` and the scaling at dump `55`. For route 2, the 3 fields are at dump `56`, `57` and `58`.

A reader that decodes a block follows the dump column. A host that reads 1 parameter uses the
parameter offset.
