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
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(16).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 78],
      bytes(10, fill: l_red)[LM  8976PE],
      bytes(110, fill: l_payload)[110 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 120, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [parameters 0–109]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The PCED bulk],
)

The size is 120 on the wire, written `00 78`. The frame is 128 bytes.

== The instrument blocks

The 8 instruments occupy the first 96 bytes in 8 blocks of 12 parameters. Instrument 1 starts at
parameter 0, instrument 2 at 12, and so on.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`+0`], [Maximum Notes], [0–8],
    [`+1`], [Voice Number MSB], [0–1],
    [`+2`], [Voice Number], [0–127],
    [`+3`], [Receive Channel], [0–16, 16 = omni],
    [`+4`], [Low Note Limit], [0–127],
    [`+5`], [High Note Limit], [0–127],
    [`+6`], [Instrument Detune], [0–14, centre 7],
    [`+7`], [Note Shift], [0–48, centre 24],
    [`+8`], [Volume], [0–99],
    [`+9`], [Output Assign], [0 off, 1 output I, 2 output II, 3 both],
    [`+10`], [LFO Select], [0 off, 1 instrument 1, 2 instrument 2, 3 vibrato],
    [`+11`], [Micro Tune Enable], [0–1],
  ),
  caption: [The 12 parameters of an instrument],
)

The complete voice number is `MSB << 7 | Voice Number`, i.e. 0 to 159. The *Maximum Notes* field is
the maximum number of notes of the instrument, not its voice number.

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

== Parameter change

A PCED parameter is written by a parameter change with subgroup `00` and a parameter number from 0
to 109.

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
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [parameter 0–109]),
    (l_purple, [value]),
  ),
  caption: [A PCED parameter change],
)

The parameter numbers 110 to 122 have no definition. The numbers 123 to 127 address the system, the
effect, the micro-tuning and the program change table, which share subgroup `00`. For instance, the
receive channel of instrument 1 is set to 1 by `F0 43 10 10 03 01 F7`.

== The performance in Single mode

The performance edit buffer exists whatever the mode. A parameter change with subgroup `00` writes
it even when the instrument plays a single voice. The performance is heard in Performance mode, when
a program change selects a performance memory.
