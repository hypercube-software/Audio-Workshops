#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Performance Controllers", l: "chap-perf-controllers")

The Performance Controllers structure holds the modulation wheel, foot controller, pitch bend and
portamento settings of a Performance. It is 9 bytes long (`0x09`), offsets `50` to `58`; a
`DMP_BLOCK` answer is 20 bytes (`0x14`). It is used at the 2 addresses of #cref(<chap-perf-map>):

- Current Performance Controllers at `0x600050`, the edit buffer;
- User Performance Controllers at `0x70pp50`, where `pp` is the User Performance number `00` to `7F`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`50`], [1], [MW Filter Control], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`51`], [1], [MW LFO Pitch Modulation Depth], [`00` to `7F`], [`0A`],
    [`52`], [1], [MW LFO Filter Modulation Depth], [`00` to `7F`], [`00`],
    [`53`], [1], [Bend Pitch Control], [`28` to `58` = −24 to +24 semitones; `42` = +2], [`42`],
    [`54`], [1], [FC Filter Control], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`55`], [1], [Reserved], [`00`], [`00`],
    [`56`], [1], [FC LFO Filter Modulation Depth], [`00` to `7F`], [`00`],
    [`57`], [1], [Portamento Switch], [`00` = off; `01` = on], [`00`],
    [`58`], [1], [Portamento Time], [`00` to `7F`], [`00`],
  ),
  caption: [The Performance Controllers structure],
)
