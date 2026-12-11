#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The system parameters", l: "chap-system-params")

The system parameters travel in a `WPARAM`, in groups `05` and `06`. The generic message layout is in
#cref(<chap-frames>).

== The system group

Group `05` carries the transpose, the master tune and the controller reset. The byte `b` of the
message is `00`.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*]),
    [`01`], [`00`], [`04`], [`01`], [`7F`], [TRANSPOSE], [−12…+12],
    [`00`], [`00`], [`05`], [`01`], [`7F`], [MASTER TUNE], [−50…+50],
    [`02`], [`00`], [`01`], [`01`], [`77`], [CONTROLLER RESET], [`00` hold; `08` reset],
  ),
  caption: [The parameters of the system group],
)

== The system MIDI group

Group `06` carries the device number, `EXCLUSIVE ON/OFF`, the program change and the 2 channels.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*]),
    [`03`], [`00`], [`00`], [`01`], [`7F`], [DEVICE NUMBER], [0–15; 16 = all],
    [`03`], [`00`], [`01`], [`01`], [`7B`], [EXCLUSIVE ON/OFF], [`00` off; `04` on],
    [`02`], [`00`], [`01`], [`01`], [`7C`], [PROGRAM CHANGE], [`00` off; `01` on],
    [`00`], [`00`], [`02`], [`01`], [`7F`], [VOICE RECEIVE CHANNEL], [0–15; 16 = omni],
    [`01`], [`00`], [`03`], [`01`], [`7F`], [VECTOR CHANNEL], [0–15],
  ),
  caption: [The parameters of the system MIDI group],
)

The device number is the value that the byte `1n` or `0n` of a message carries. The value `16`
addresses every instrument. A `QBULKDMP` sent to the instrument is answered under the device number
stored here.

The voice receive channel is the channel of the notes in VOICE mode, with `16` for omni. The vector
channel is the channel that receives CC 16 and CC 17 in MULTI mode.

=== The EXCLUSIVE ON/OFF parameter <sec-exclusive>

`EXCLUSIVE ON/OFF` opens or closes the reception of the `WPARAM` messages. It sits at subtype *ST* =
`03`, `F1 F2` = `00 01`, `B1 B2` = `01 7B`, with the value `04` for on and `00` for off.

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Value*], [*State*]),
    [`00`], [Off: `WPARAM` messages are ignored],
    [`04`], [On: `WPARAM` messages are applied],
  ),
  caption: [The values of `EXCLUSIVE ON/OFF`],
)

A `SWITCH` is still applied when `EXCLUSIVE ON/OFF` is off, and so is the `BULKDMP` reception. Program
change reception has its own setting, at `B1 B2` = `01 7C`.
