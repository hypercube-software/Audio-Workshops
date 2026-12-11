#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The multi parameters", l: "chap-multi-params")

The multi parameters travel in a `WPARAM`, in group `04`. The generic message layout is in
#cref(<chap-frames>).

== The common parameters

Group `04` carries the multi parameters. The byte `b` of the message selects the channel `0` to `15`;
the common parameters use the channel `0` as a placeholder.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*]),
    [`08`], [`00`], [`00`], [`01`], [`7F`], [EFFECT TYPE], [0–15],
    [`09`], [`00`], [`01`], [`01`], [`7F`], [EFFECT BALANCE], [0–127],
    [`0A`], [`00`], [`05`], [`01`], [`7F`], [GROUP1 EFFECT SEND LEVEL], [0–127],
    [`0A`], [`00`], [`06`], [`01`], [`7F`], [GROUP2 EFFECT SEND LEVEL], [0–127],
    [`07`], [`00`], [`07`], [`01`], [`7D`], [GROUP2 OUTPUT SELECT],
      [`00` out 1; `02` out 2],
    [`07`], [`00`], [`07`], [`01`], [`7E`], [GROUP1 OUTPUT SELECT],
      [`00` out 1; `01` out 2],
    [`0B`], [`00`], [`0D`], [`01`], [`7F`], [MULTI NAME 1], [32–127, ASCII],
    [`0B`], [`00`], [`0E`], [`01`], [`7F`], [MULTI NAME 2], [32–127],
    [`0B`], [`00`], [`0F`], [`01`], [`7F`], [MULTI NAME 3], [32–127],
    [`0B`], [`00`], [`10`], [`01`], [`7F`], [MULTI NAME 4], [32–127],
    [`0B`], [`00`], [`11`], [`01`], [`7F`], [MULTI NAME 5], [32–127],
    [`0B`], [`00`], [`12`], [`01`], [`7F`], [MULTI NAME 6], [32–127],
    [`0B`], [`00`], [`13`], [`01`], [`7F`], [MULTI NAME 7], [32–127],
    [`0B`], [`00`], [`14`], [`01`], [`7F`], [MULTI NAME 8], [32–127],
    [`05`], [`00`], [`15`], [`01`], [`7F`], [ASSIGN MODE],
      [`00` 32/0; `01` 24/8; `02` 16/16],
  ),
  caption: [The common parameters of the multi],
)

The assign mode distributes the notes of the 32 voices: 32 voices with 0 reserved, 24 with 8
reserved, or 16 with 16 reserved.

== The channel parameters

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*]),
    [`00`], [`00`], [`00`], [`01`], [`77`], [VOICE SWITCH], [`00` off; `80` on],
    [`06`], [`00`], [`00`], [`01`], [`7B`], [SEND GROUP], [`00` group 1; `04` group 2],
    [`00`], [`00`], [`01`], [`01`], [`7F`], [VOICE MEMORY],
      [`0` internal; `1` preset 1; `2` preset 2],
    [`00`], [`00`], [`02`], [`01`], [`7F`], [VOICE NUMBER], [0–63],
    [`01`], [`00`], [`03`], [`01`], [`7F`], [VOLUME], [0–99 (inverted scale)],
    [`02`], [`00`], [`04`], [`01`], [`7F`], [DETUNE], [−50…+50],
    [`03`], [`00`], [`05`], [`01`], [`7F`], [NOTE SHIFT], [−24…+24],
    [`04`], [`00`], [`06`], [`01`], [`7F`], [PAN],
      [`0` left, `1` left centre, `2` centre, `3` right centre, `4` right, `5` voice],
  ),
  caption: [The parameters of a channel],
)

`VOLUME` is inverted: `00` is the maximum and `7F` the minimum.

The voice memory selects the location of the voice: the internal memory, which holds the user voices
and the 2 card banks, or 1 of the 2 preset memories. The voice number runs from `0` to `63`, the
number of voices in a bank.

The factory bank holds 8 named multis, `Popular`, `Modern`, `Funky`, `Ballad`, `Jazz`, `Big Band`,
`Symphony` and `WindEns.`, then 8 multis named `Initial`.
