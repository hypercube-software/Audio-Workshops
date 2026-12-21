#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Performance Common FX", l: "chap-perf-effects")

The Performance Common FX structure holds the 3 effect types and the Variation parameters of a
Performance. It is used at the 3 addresses of #cref(<chap-perf-map>):

- Current Performance Common FX at `0x600040`, 23 bytes (`0x17`), offsets `40` to `56`;
- User Performance Common FX of Bank 1 at `0x70pp40`, 21 bytes (`0x15`), offsets `40` to `54`;
- User Performance Common FX of Bank 2 at `0x78pp40`, 21 bytes (`0x15`), offsets `40` to `54`.

A `DMP_BLOCK` answer is 34 bytes (`0x22`) for the current block and 32 bytes (`0x20`) for a User
block.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`40`], [2], [Reverb Type], [2-byte type code; see the Reverb type list], [`01 00`],
    [`42`], [2], [Chorus Type], [2-byte type code; see the Chorus type list], [`41 00`],
    [`44`], [2], [Variation Type], [2-byte type code; see the Variation type list], [`05 00`],
    [`46`], [2], [Variation Parameter 1], [14-bit value; see the effect parameter list], [depends on type],
    [`48`], [2], [Variation Parameter 2], [14-bit value; see the effect parameter list], [depends on type],
    [`4A`], [2], [Variation Parameter 3], [14-bit value; see the effect parameter list], [depends on type],
    [`4C`], [2], [Variation Parameter 4], [14-bit value; see the effect parameter list], [depends on type],
    [`4E`], [2], [Variation Parameter 5], [14-bit value; see the effect parameter list], [depends on type],
    [`50`], [2], [Variation Parameter 10], [14-bit value; see the effect parameter list], [depends on type],
    [`52`], [1], [Reserved], [`40`], [`40`],
    [`53`], [1], [FC Variation Control Depth], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`54`], [1], [Send Chorus to Reverb], [`00` to `7F`], [`00`],
    [`55`], [1], [Variation on Layer Reverb Send], [`00` to `7F`; current Performance only], [`28`],
    [`56`], [1], [Variation on Layer Chorus Send], [`00` to `7F`; current Performance only], [`00`],
  ),
  caption: [The Performance Common FX structure],
)

The Data List prints the Variation parameter rows as "Vari. Param 1" to "Vari. Param 5" and
"Vari. Param 10", with no rows for parameters 6 to 9. #cref(<chap-xg-effects>) gives the type codes
and the parameter lists; the Performance effects use the same type codes as the XG Effect 1 unitary
blocks. Each type code and each Variation parameter is a 2-byte value.

Offsets `55` and `56` exist only in the Current Performance Common FX block; the User Performance
Common FX block ends at offset `54`.
