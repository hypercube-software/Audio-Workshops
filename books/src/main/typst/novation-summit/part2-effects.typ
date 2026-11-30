#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effects", l: "chap-effects")

The effect block starts at `0xC5`. The 3 time-domain effects share the *FX global routing* field, which selects their
order. The tables use offsets relative to the start of the block.

== Distortion and routing

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`00`], [1], [Distortion level], [`00`], [`00` to `7F`],
    [`02`], [1], [FX bypass], [`00`], [`00` off, `01` on],
    [`03`], [1], [FX global routing], [`00`], [`00` to `06`; see @sec-fx-routing],
  ),
  caption: [Distortion and the global effect routing],
)

The routing field selects the order of the chorus (C), the delay (D) and the reverb (R). The value `00` is the
parallel routing; the 6 other values chain the 3 effects in a different order.

== Delay

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`05`], [1], [Delay level], [`00`], [`00` to `7F`],
    [`06`], [1], [Delay time], [`40`], [`00` to `7F`],
    [`07`], [1], [Delay LR ratio], [`00`], [`00` to `0A`; see @sec-delay-ratio],
    [`08`], [1], [Delay width], [`7F`], [`00` to `7F`],
    [`09`], [1], [Delay sync], [`00`], [`00` off, `01` on],
    [`0A`], [1], [Delay sync time], [`07`], [`00` to `12`; see @sec-delay-sync],
    [`0B`], [1], [Delay feedback], [`40`], [`00` to `7F`],
    [`0C`], [1], [Delay low-pass damping], [`55`], [`00` to `7F`],
    [`0D`], [1], [Delay high-pass damping], [`00`], [`00` to `7F`],
    [`0E`], [1], [Delay slew rate], [`20`], [`00` to `7F`],
    [`0F`], [1], [Delay time mode], [`00`],
      [`00` Normal, `01` Double, `02` Treble, `03` QuadLoFi, `04` HexVLoFi; `04` is a firmware 2.0 value],
    [`10`], [1], [Unknown], [`00`], [Unknown],
    [`11`], [1], [Unknown], [`00`], [Unknown],
  ),
  caption: [The delay],
)

The delay time mode lowers the sample rate of the delay to extend its maximum time, and degrades the tone to emulate a
vintage digital or tape delay. The 4 modes are the 4 sample rates of the effect; the normal mode keeps the full rate.

== Reverb

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`12`], [1], [Reverb level], [`00`], [`00` to `7F`],
    [`13`], [1], [Reverb type], [`01`], [`00` Small, `01` Medium, `02` Large],
    [`14`], [1], [Reverb time], [`5A`], [`00` to `7F`],
    [`15`], [1], [Damping low-pass], [`32`], [`00` to `7F`],
    [`16`], [1], [Damping high-pass], [`01`], [`00` to `7F`],
    [`17`], [1], [Reverb size], [`40`], [`00` to `7F`],
    [`18`], [1], [Reverb mod], [`40`], [`00` to `7F`],
    [`19`], [1], [Reverb mod rate], [`04`], [`00` to `7F`],
    [`1A`], [1], [Reverb low-pass], [`4A`], [`00` to `7F`],
    [`1B`], [1], [Reverb high-pass], [`00`], [`00` to `7F`],
    [`1C`], [1], [Reverb pre-delay], [`28`], [`00` to `7F`],
    [`1D`], [1], [Unknown], [`00`], [Unknown],
  ),
  caption: [The reverb],
)

The type selects the size of the room. The size field adjusts the room independently of the type. The 2 damping fields
shape the low and high ends of the tail, and the 2 filter fields shape the input of the reverb.

== Chorus

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`1E`], [1], [Chorus level], [`00`], [`00` to `7F`],
    [`1F`], [1], [Chorus type], [`01`], [`00` 2 tap, `01` 4 tap, `02` Ensemble],
    [`20`], [1], [Chorus rate], [`14`], [`00` to `7F`],
    [`21`], [1], [Chorus mod depth], [`40`], [`00` to `7F`],
    [`22`], [1], [Chorus feedback], [`40`], [−64 to +63, `40` is 0],
    [`23`], [1], [Chorus low-pass], [`5A`], [`00` to `7F`],
    [`24`], [1], [Chorus high-pass], [`02`], [`00` to `7F`],
    [`25`], [1], [Chorus mode], [`00`], [`00` Chorus, `01` Flanger, `02` Phlanger],
  ),
  caption: [The chorus],
)

The chorus mode is a firmware 2.0 field. *Chorus* is the classic chorus, *Flanger* is a flanger and *Phlanger* is a
flanger tuned to produce phaser-like effects.
