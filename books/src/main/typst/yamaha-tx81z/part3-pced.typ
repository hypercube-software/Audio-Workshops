#import "../common/settings.typ": *
#import "lib.typ": *

#part("Performance, system and effects")

#chapter("PCED block", l: "chap-pced")

PCED is the performance block in the edit buffer. It holds 110 bytes: 8 instrument blocks of 12
parameters, then the common parameters and the name. It travels as a bulk with format `7E` and the
header `LM  8976PE`.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, 0x50, 0x60, 0x70),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 78],
      bytes(10, fill: l_red)[#"LM  8976PE"],
      bytes(110, fill: l_payload)[110 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [memory block format with an ASCII header]),
    (l_green, [size 120, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [parameters 0–109]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The PCED bulk],
)

The message is 128 bytes.

The 110 bytes of a performance split in 2 parts:

#figure(
  grid(
    columns: (96fr, 14fr),
    stroke: 0.5pt,
    fill: (_, _) => l_payload,
    inset: 6pt,
    align: center + horizon,
    [instruments], [common],
  ),
  caption: [The 110 bytes of a performance],
)

== The instrument blocks

The 8 instruments occupy the first 96 bytes in 8 blocks of 12 parameters. Instrument 1 starts at
parameter *0*, instrument 2 at *12*, and so on.

#kfigure(
  ptable(
    columns: (auto, 1fr, auto, auto, auto, auto, auto, auto, auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*], [*I1*], [*I2*], [*I3*], [*I4*], [*I5*], [*I6*], [*I7*], [*I8*]),
    [`+0`], [Maximum Notes], [0–8], [0], [12], [24], [36], [48], [60], [72], [84],
    [`+1`], [Voice Number MSB], [0–1], [1], [13], [25], [37], [49], [61], [73], [85],
    [`+2`], [Voice Number], [0–127], [2], [14], [26], [38], [50], [62], [74], [86],
    [`+3`], [Receive Channel], [0–16, 16 = omni], [3], [15], [27], [39], [51], [63], [75], [87],
    [`+4`], [Low Note Limit], [0–127], [4], [16], [28], [40], [52], [64], [76], [88],
    [`+5`], [High Note Limit], [0–127], [5], [17], [29], [41], [53], [65], [77], [89],
    [`+6`], [Instrument Detune], [0–14, centre 7], [6], [18], [30], [42], [54], [66], [78], [90],
    [`+7`], [Note Shift], [0–48, centre 24], [7], [19], [31], [43], [55], [67], [79], [91],
    [`+8`], [Volume], [0–99], [8], [20], [32], [44], [56], [68], [80], [92],
    [`+9`], [Output Assign], [0 off, 1 output I, 2 output II, 3 both], [9], [21], [33], [45], [57], [69], [81], [93],
    [`+10`], [LFO Select], [0 off, 1 instrument 1, 2 instrument 2, 3 vibrato], [10], [22], [34], [46], [58], [70], [82], [94],
    [`+11`], [Micro Tune Enable], [0–1], [11], [23], [35], [47], [59], [71], [83], [95],
  ),
  caption: [The 12 parameters of an instrument],
)

The complete voice number is `MSB << 7 | Voice Number`, i.e. 0 to 159. The *Maximum Notes* field
sets how many notes the instrument plays at once.

== The common parameters

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Parameter*], [*Name*], [*Range*]),
    [96], [Micro Tune Table], [0–12],
    [97], [Assign Mode], [0 normal, 1 alternate],
    [98], [Effect Select], [0–3],
    [99], [Key], [0–11, C to B],
    [100–109], [Performance Name, characters 1–10], [32–127, ASCII],
  ),
  caption: [The common parameters of the PCED block],
)

The *Key* parameter selects the key that the micro-tuning edits, according to the micro-tuning table
selected in parameter 96.

== `CMD_PARAM`

`CMD_PARAM` writes a PCED parameter with subgroup `00` and a parameter number from 0 to 109.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[10],
      bytes(1, fill: l_orange)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [parameter 0–109]),
    (l_purple, [value]),
  ),
  caption: [`CMD_PARAM` for PCED],
)

The parameter numbers 110 to 122 have no definition. The numbers 123 to 127 address the system, the
effect, the micro-tuning and the program change table, which share subgroup `00`. For instance, the
receive channel of instrument 1 is set to 1 by `F0 43 10 10 03 01 F7`.

== The performance in Single mode

The performance edit buffer exists whatever the mode. `CMD_PARAM` with subgroup `00` writes it even when the instrument plays a single voice. The performance is heard in Performance mode, when
a program change selects a performance memory.
