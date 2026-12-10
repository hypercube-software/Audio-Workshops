#import "../common/settings.typ": *
#import "lib.typ": *

#part("Setup")

#chapter("Setup and program change table", l: "chap-setup")

The setup holds the master tuning, the MIDI switches and the program change table. Its bulk block
`0066SY` occupies 288 bytes: 32 bytes of setup and 256 bytes of table, i.e. 128 entries of 2 bytes.
The message is 322 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, none, none, 0x140),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7A],
      bytes(2, fill: l_green)[02 3A],
      bytes(10, fill: l_red)[LM  0066SY],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[tt],
      bytes(1, fill: l_purple)[mm],
      bytes(32, fill: l_yellow)[32 setup bytes],
      bytes(48, fill: l_yellow)[… 256 table bytes …],
      bytes(1, fill: l_gray)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(14)[ ],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 314]),
    (l_red, [setup identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
    (l_yellow, [32 setup bytes, then the 256 table bytes]),
  ),
  caption: [The setup bulk],
)

The size 314 is written `02 3A`: 26 bytes of header content and 288 data bytes.

== The 32 setup bytes

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [`0`], [0], [1], [Master note shift], [−63 to +63],
    [`1`], [1], [1], [Master fine tune], [−63 to +63],
    [`2`], [2], [1], [Keyboard transmit channel], [0–15],
    [`3`], [3], [1], [Voice receive channel], [0–15, 16 = omni],
    [`4`], [4], [1], [Local switch], [0 = off, 1 = on],
    [`5`], [5], [1], [Device number], [0 = off, 1–16, 17 = all],
    [`6`], [6], [1], [Bulk protect switch], [0 = off, 1 = on],
    [`7`], [7], [1], [Program change switch], [0 = off, 1 = normal, 2 = drum, 3 = table],
    [`8`], [8], [1], [Volume control device number], [0–119],
    [`9`], [9], [1], [Controller reset], [0 = off, 1 = on],
    [`10`], [10], [1], [Card 1 bank], [0 = bank 1, 1 = bank 2],
    [`11`], [11], [1], [Card 2 bank], [0 = bank 1, 1 = bank 2],
    [`12`], [12], [1], [Effect switch], [0 = off, 1 = on],
    [`13`], [13], [1], [MDR interval time], [1–10],
    [`14`], [14], [1], [Poly after touch switch], [0 = off, 1 = on],
    [`15`], [15], [1], [Control change switch], [0 = off, 1 = on],
    [`16`], [16], [1], [Output select], [0 = normal, 1 = individual],
    [`17` to `20`], [17–20], [4], [MIDI Control 1–4 device numbers], [0–120, 121 = after touch],
    [`21`], [21], [1], [Play fix velocity], [0 = off, 1–127],
    [`22`], [22], [1], [Key-on velocity curve], [0–7],
    [`23`], [23], [1], [Reserved, addressable], [0–127],
    [`24`], [24], [1], [SRAM waveform start number], [0–64],
    [`25`], [25], [1], [Likely sample start number], [0–64],
    [`26`], [26], [1], [Wave RAM default select], [0 = volume, 1 = non-volume],
    [`27` to `31`], [N/A], [5], [Reserved], [0],
  ),
  caption: [The setup bytes],
)

The table byte `04` of CMD_PARAM accepts the addresses 0 to 26, and each address writes the bulk
offset of the same number. The addresses 27 to 31 have no effect.

#caveat[
  The bulk receiver ignores the offsets 24, 25 and 26: they must be written with CMD_PARAM.
  A reserved field is not necessarily zero on reception.
]

Offset 25 is reserved in the SY85. On the TG-500 its value is 64, and it is likely the sample start
number; the role is not confirmed.

== The program change table

The 256 bytes after the setup form 128 entries of 2 bytes: a bank and a program number.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Byte*], [*Field*], [*Range*]),
    [0], [Bank], [0–127],
    [1], [Program number], [0–127],
  ),
  caption: [The 2 bytes of a program change table entry],
)


The default table maps the entries 0 to 63 to bank `00` and program 0 to 63, and the entries 64 to
127 to bank `03` and program 0 to 63. The bank `00` is INT1 and the bank `03` is INT2.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Bank*], [*Source*], [*Play mode*]),
    [`00` and `03`], [VCE INT1 and INT2], [Voice],
    [`40`], [PFM, performance], [Performance],
    [`56`], [MLT, multi], [Not entered by the table],
  ),
  caption: [The banks of the table],
)


An entry is applied like a Bank Select followed by a Program Change, when the program change switch
is at `tbl` (3). The switch at `nrm` (1) ignores the table and selects the voice of the program
number directly.

The table is written by CMD_PARAM with the table byte `07`: the sub-group is the entry, from 0 to 127;
the parameter 0 is the bank and the parameter 1 the program number.

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[07],
      bytes(1, fill: l_red)[ss],
      bytes(2, fill: l_purple)[param],
      bytes(2, fill: l_purple)[value],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_green, [model ID]),
    (l_orange, [program change table]),
    (l_red, [entry 0–127]),
    (l_purple, [0 bank or 1 program, and the value]),
  ),
  caption: [CMD_PARAM on the program change table],
)

The manual limits the sub-group to 0 to 63, while the table has 128 entries; the instrument accepts
the entry 64.

== The banks and the table

The bank of an entry decides the play mode:

- A voice entry enters *Voice mode*.
- A performance entry enters *Performance mode*.
- A multi entry selects the multi and keeps the *play mode*.

The PLAY MODE button, or the SW1 parameter of CMD_SWITCH, enters *Multi mode*.
