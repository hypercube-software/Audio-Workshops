#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Program globals", l: "chap-globals")

The last 32 bytes of a program hold the name, the 4 patch selects, the global bend and glide settings and the
effect. They follow the 6 voice blocks, at offsets `498` to `529`.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Content*]),
    [`498`], [11], [Program name], [ASCII, 11 bytes, padded with spaces],
    [`509`], [1], [Patch 1], [Patch select 1, 6 bits, and Program Pressure, 2 bits],
    [`510`], [1], [Patch 2], [Patch select 2, 6 bits],
    [`511`], [1], [Patch 3], [Patch select 3, 6 bits],
    [`512`], [1], [Patch 4], [Patch select 4, 6 bits],
    [`513`], [1], [Pitch table switch], [Reserved high nibble, switch in the low nibble],
    [`514`], [1], [Program glide time], [Glide of the program],
    [`515`], [1], [Delay and bend], [Delay factor in the high nibble, global bend range in the low nibble],
    [`516`], [1], [Program restrike], [Restrike of the program],
    [`517`], [1], [Program timbre], [Timbre of the program],
    [`518`], [1], [Program release], [Release of the program],
    [`519`], [1], [Effect parameter 1], [First effect parameter],
    [`520`], [1], [Effect parameter 2], [Second effect parameter],
    [`521`], [1], [Effect parameter 3], [Third effect parameter],
    [`522`], [1], [Effect parameter 4], [Fourth effect parameter],
    [`523`], [1], [Effect parameter 5], [Fifth effect parameter],
    [`524`], [1], [Effect parameter 6], [Sixth effect parameter],
    [`525`], [1], [Effect parameter 7], [Seventh effect parameter],
    [`526`], [1], [Effect parameter 8], [Eighth effect parameter],
    [`527`], [1], [FX1 mix], [Mix of the first effect bus],
    [`528`], [1], [FX2 mix], [Mix of the second effect bus],
    [`529`], [1], [Effect select], [Type of effect, `0` to `21`],
  ),
  caption: [The global bytes of a program],
) <tab-program-globals>

== The name

The program name occupies 11 bytes, from offset `498` to `508`, in ASCII. A shorter name is completed with
spaces, so the 11 bytes always travel in the message.

== The patch selects

The 4 patch selects choose a combination of active voices, and the 2 *Patch Select* buttons of the panel pick
1 of the 4. Offset `509` carries patch select 1 in its 6 low bits and the Program Pressure in its 2 high bits.
Offsets `510` to `512` carry patch selects 2 to 4 on 6 bits.

== The pitch table switch

Offset `513` holds the switch of the custom pitch table in its low nibble, and reserves the high nibble at `0`.
A switch of `1` replaces the last 2 voice blocks with the pitch table of #cref(<chap-program>).

== The delay and the bend

Offset `515` holds the *delay factor* in its high nibble and the *global bend range* in its low nibble. The
delay factor selects `X1`, `X2`, `X4` or `X8`; the bend range sets the range of the pitch bend, in semitones.

== The effect

Offsets `519` to `526` hold the 8 effect parameters. Offsets `527` and `528` hold the 2 effect mixes, FX1 and
FX2. Offset `529` selects the effect type, from `0` to `21`.

The same 8 parameters, 2 mixes and type are also reachable through pages `29` to `31` of the parameter path.
#cref(<chap-effects>) gives the meaning of each parameter for each type.
