#import "../common/settings.typ": *
#import "lib.typ": *

#part("System and transfers")

#chapter("The system block", l: "chap-system")

The system block holds the settings of the machine. It takes 9 bytes in the message. The message is
`F0 43 0n 7E 00 13 LM  0012SY <9 bytes> ck F7`. The `BULKDMP`
#ident("LM  0012SY") carries it.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Address*], [*Field*], [*Range or content*]),
    [`00`], [DEVICE NUMBER], [0–15; 16 = all],
    [`01`–`02`], [Status flags], [Controller reset, exclusive, program change, channels],
    [`03`], [VOICE RECEIVE CHANNEL], [0–15; 16 = omni],
    [`04`], [VECTOR CHANNEL], [0–15],
    [`05`–`06`], [TRANSPOSE], [−12…+12],
    [`07`–`08`], [MASTER TUNE], [−50…+50],
  ),
  caption: [The 9 bytes of the system block],
)

The 2 flag bytes carry the state of the controller reset, `EXCLUSIVE ON/OFF`, the program change
reception and the 2 channels.

#caveat[
  The assignment of the individual bits inside the bytes `01` and `02` remains to be confirmed. This
  guide gives the parameters that these flags mirror, and a reader copies the 2 bytes unchanged from a
  dump.
]
