#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Enumerations", l: "chap-enums")

The enumerations below are shared by several chapters. Each section lists the values once; the
chapters that use them give a reference.

== The vector modes <sec-vector-modes>

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Value*], [*Mode*]),
    [`0`], [Off or Auto],
    [`1`], [LEVEL],
    [`2`], [DETUNE],
  ),
  caption: [The vector modes],
)

== The switch codes <sec-switch-codes>

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Code*], [*Switch*]),
    [`00`], [VECTOR],
    [`01`], [Undocumented],
    [`02`], [←],
    [`03`], [→],
    [`04`], [+1],
    [`05`], [−1],
    [`06`], [VOICE],
    [`07`], [MULTI],
    [`08`], [EDIT/COMPARE],
    [`09`], [STORE/COPY],
    [`0A`], [CARD],
    [`0B`], [INTERNAL],
    [`0C`], [PRESET],
    [`0D`], [BANK SELECT 1],
    [`0E`], [BANK SELECT 2],
    [`0F`], [BANK SELECT 3],
    [`10`], [BANK SELECT 4],
    [`11`], [BANK SELECT 5],
    [`12`], [BANK SELECT 6],
    [`13`], [BANK SELECT 7],
    [`14`], [BANK SELECT 8],
    [`15`], [PROGRAM SELECT 1],
    [`16`], [PROGRAM SELECT 2],
    [`17`], [PROGRAM SELECT 3],
    [`18`], [PROGRAM SELECT 4],
    [`19`], [PROGRAM SELECT 5],
    [`1A`], [PROGRAM SELECT 6],
    [`1B`], [PROGRAM SELECT 7],
    [`1C`], [PROGRAM SELECT 8],
    [`1D`], [DEMO],
    [`1E`], [UTILITY],
    [`21`], [PAGE ◀],
    [`22`], [PAGE ▶],
    [`25`], [EFFECT BYPASS],
  ),
  caption: [The switch codes],
)

== The effect types <sec-effect-types>

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Value*], [*Effect*]),
    [`00`], [Rev Hall],
    [`01`], [Rev Room],
    [`02`], [Rev Plate],
    [`03`], [Rev Club],
    [`04`], [Rev Metal],
    [`05`], [Delay 1],
    [`06`], [Delay 2],
    [`07`], [Delay 3],
    [`08`], [Doubler],
    [`09`], [Ping-Pong],
    [`0A`], [Pan Ref],
    [`0B`], [Early Ref],
    [`0C`], [Gate Rev],
    [`0D`], [Dly&Rev 1],
    [`0E`], [Dly&Rev 2],
    [`0F`], [Dist&Rev],
  ),
  caption: [The 16 effect types],
)
