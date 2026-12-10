#import "../common/settings.typ": *
#import "lib.typ": *

#part("Setup and effects")

#chapter("Setup and program change table", l: "chap-setup")

The setup holds the master tuning, the MIDI switches and the program change table. Its bulk block
`0066SY` occupies 288 bytes: 32 bytes of setup and 256 bytes of table, i.e. 128 entries of 2 bytes.
The frame is 322 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, none, 0x140),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7A],
      bytes(2, fill: l_green)[02 3A],
      bytes(10, fill: l_red)[LM  0066SY],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_purple)[00],
      bytes(32, fill: l_yellow)[32 setup bytes],
      bytes(32, fill: l_yellow)[256 table bytes],
      bytes(1, fill: l_gray)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(14, fill: white)[],
    ),
    (l_blue, [bulk and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 314]),
    (l_red, [setup identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
    (l_yellow, [288 data bytes: 32 setup, then the 256-byte table]),
  ),
  caption: [The setup bulk],
)

The size 314 is written `02 3A`: 26 bytes of header content and 288 data bytes.

== The 32 setup bytes

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [`0`], [0], [Master note shift], [−63 to +63],
    [`1`], [1], [Master fine tune], [−63 to +63],
    [`2`], [2], [Keyboard transmit channel], [1–16],
    [`3`], [3], [Voice receive channel], [1–16, omni],
    [`4`], [4], [Local switch], [Off or on],
    [`5`], [5], [Device number], [Off, 1–16, all],
    [`6`], [6], [Bulk protect switch], [Off or on],
    [`7`], [7], [Program change switch], [Off, normal, drum, table],
    [`8`], [8], [Volume control device number], [0–120, after touch],
    [`9`], [9], [Controller reset], [Off or on],
    [`10`], [10], [Card 1 bank], [Bank 1 or 2],
    [`11`], [11], [Card 2 bank], [Bank 1 or 2],
    [`12`], [12], [Effect switch], [Off or on],
    [`13`], [13], [MDR interval time], [1–10],
    [`14`], [14], [Poly after touch switch], [Off or on],
    [`15`], [15], [Control change switch], [Off or on],
    [`16`], [16], [Output select], [Normal or individual],
    [`17` to `20`], [17–20], [MIDI Control 1–4 device numbers], [0–120, after touch],
    [`21`], [21], [Play fix velocity], [Off, 1–127],
    [`22`], [22], [Key-on velocity curve], [0–7],
    [`23`], [23], [Reserved, addressable], [0–127],
    [`24`], [24], [SRAM waveform start number], [0–64],
    [`25`], [25], [Likely sample start number], [0–64],
    [`26`], [26], [Wave RAM default select], [Volume or non-volume],
   [`27` to `31`], [—], [Reserved], [0],
  ),
  caption: [The setup bytes],
)

The parameter change table `04` accepts the addresses 0 to 26, and each address writes the bulk
offset of the same number. The addresses 27 to 31 have no effect.

#caveat[
  The bulk receiver ignores the offsets 24, 25 and 26: they must be written with a parameter change.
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
  caption: [The 2 bytes of an entry],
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

The table is written by the parameter change table `07`: the sub-group is the entry, from 0 to 127;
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
      bytes(2, fill: l_purple)[p_msb p_lsb],
      bytes(2, fill: l_purple)[v_msb v_lsb],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change and device number]),
    (l_green, [model ID]),
    (l_orange, [program change table]),
    (l_red, [entry 0–127]),
    (l_purple, [0 bank or 1 program, and the value]),
  ),
  caption: [A program change table parameter change],
)

The manual limits the sub-group to 0 to 63, while the table has 128 entries; the instrument accepts
the entry 64.

== The banks and the table

The 2 sources do not mix: a voice entry selects a voice and enters Voice mode, a performance entry
selects a performance and enters Performance mode, and a multi entry selects a multi without
changing the play mode. The PLAY MODE key, or the switch remote SW1, enters Multi mode.
