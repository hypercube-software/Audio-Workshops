#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Performance Common CC", l: "chap-perf-controllers")

The Performance Common CC structure holds the modulation wheel, foot controller, pitch bend and
portamento settings of a Performance. It is 9 bytes long (`0x09`), offsets `60` to `68`; a
`DMP_BLOCK` answer is 20 bytes (`0x14`). It is used at the 3 addresses of #cref(<chap-perf-map>):

- Current Performance Common CC at `0x600060`, the edit buffer;
- User Performance Common CC of Bank 1 at `0x70pp60`;
- User Performance Common CC of Bank 2 at `0x78pp60`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`60`], [1], [MW Filter Control], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`61`], [1], [MW LFO Pitch Modulation Depth], [`00` to `7F`], [`0A`],
    [`62`], [1], [MW LFO Filter Modulation Depth], [`00` to `7F`], [`00`],
    [`63`], [1], [Bend Pitch Control], [`28` to `58` = −24 to +24 semitones; `42` = +2], [`42`],
    [`64`], [1], [FC Filter Control], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`65`], [1], [Reserved], [`00`], [`00`],
    [`66`], [1], [FC LFO Filter Modulation Depth], [`00` to `7F`], [`00`],
    [`67`], [1], [Portamento Switch], [Current: `00` to `0F`, bit 0 = Layer 1 to bit 3 = Layer 4, `0` = off, `1` = on; User: `00` = off, `01` = on], [`00`],
    [`68`], [1], [Portamento Time], [`00` to `7F`], [`00`],
  ),
  caption: [The Performance Common CC structure],
)

The Data List gives the *Portamento Switch* range as `00` to `0F` in the Current Performance block
with 1 bit per Layer, and as `00` to `01` in the User Performance block. Each block is described as
printed; for the User block the Data List gives the off and on values only.
