#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("CS2x System", l: "chap-system")

Performance mode is entered with `CMD_PARAM` at `0x500006` and data `03`.

The CS2x System block at `0x500000` holds the global settings of the instrument: the Performance
Receive Channel, the MIDI Device Number, the Sound Module Mode, the keyboard settings, the
assignable controller numbers and the scene settings. The block is 26 bytes long (`0x1A`); a
`DMP_BLOCK` answer from `0x500000` is 37 bytes (`0x25`).

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [1], [Performance Receive Channel], [`00` to `0F` = channels 1 to 16], [`00`],
    [`01`], [1], [Reserved], [Returns `40` on the CS2x], [`40`],
    [`02`], [1], [Reserved], [Returns `01` on the CS2x], [`01`],
    [`03`], [1], [Reserved], [Returns `00` on the CS2x], [`00`],
    [`04`], [1], [MIDI Device Number], [`00` to `0F` = devices 1 to 16; `10` = all; `11` = off], [`10`],
    [`05`], [1], [Reserved], [Returns `01` on the CS2x], [`01`],
    [`06`], [1], [Sound Module Mode], [`00` = GS; `01` = XG; `03` = Performance], [`03`],
    [`07`], [1], [Keyboard Transpose], [`1C` to `64` = −36 to +36 semitones; `40` = 0], [`40`],
    [`08`], [1], [Keyboard Velocity Curve],
      [- `00` = Norm
       - `01` = Soft 1
       - `02` = Soft 2
       - `03` = Easy
       - `04` = Wide
       - `05` = Hard], [`00`],
    [`09`], [1], [Keyboard Fix Velocity], [`00` = off; `01` to `7F` = fixed velocity], [`00`],
    [`0A`], [1], [Keyboard Transmit Channel], [`00` to `0F` = channels 1 to 16], [`00`],
    [`0B`], [1], [MIDI Local], [`00` = off; `01` = on], [`01`],
    [`0C`], [1], [MW Control Number], [`00` to `5F` = CC 0 to 95], [`01`],
    [`0D`], [1], [FC Control Number], [`00` to `5F` = CC 0 to 95], [`10`],
    [`0E`], [1], [FV Control Number], [`00` to `5F` = CC 0 to 95], [`0B`],
    [`0F`], [1], [Knob 1 Control Number], [`00` to `5F` = CC 0 to 95], [`49`],
    [`10`], [1], [Knob 2 Control Number], [`00` to `5F` = CC 0 to 95], [`50`],
    [`11`], [1], [Knob 3 Control Number], [`00` to `5F` = CC 0 to 95], [`48`],
    [`12`], [1], [Knob 4 Control Number], [`00` to `5F` = CC 0 to 95], [`11`],
    [`13`], [1], [Knob 5 Control Number], [`00` to `5F` = CC 0 to 95], [`51`],
    [`14`], [1], [Knob 6 Control Number], [`00` to `5F` = CC 0 to 95], [`4A`],
    [`15`], [1], [Knob 7 Control Number], [`00` to `5F` = CC 0 to 95], [`47`],
    [`16`], [1], [Knob 8 Control Number], [`00` to `5F` = CC 0 to 95], [`12`],
    [`17`], [1], [Foot Switch Control Number], [`00` to `5F` = CC 0 to 95], [`40`],
    [`18`], [1], [Scene Controller], [`00` = MW; `01` = FC], [`00`],
    [`19`], [1], [Scene Mode],
      [- `00` = off
       - `01` = S1Sw
       - `02` = S2Sw
       - `03` = S.Ctl], [`00`],
  ),
  caption: [The CS2x System block],
)

The Data List prints the range of the Performance Receive Channel as `00` to `10`, and the range of
the MW, FC, FV and Foot Switch Control Numbers as `00` to `61` while giving `0` to `95` for all of
them; the instrument uses `00` to `0F` for the channel and `00` to `5F` for every control number.
The reserved bytes are read back as `40`, `01`, `00` and `01` on the instrument.

#caveat[
  *Device Number `off`.* With offset `04` set to `11`, the instrument accepts no SysEx bulk or
  parameter message. Set the byte back to `10` (`all`) or to the device number of the sender before
  a transfer.
]

A read of the block is a `CMD_QBLOCK` at `0x500000`; a write is a `CMD_PARAM` or a `DMP_BLOCK` at
the same address. The block is part of the native backup of the instrument.
