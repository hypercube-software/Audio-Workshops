#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Additional voice blocks", l: "chap-additional")

Two universal blocks extend the voice. ACED holds the additional operator parameters and the reverb
rate; ACED2 holds the after touch settings. Both travel with a 10-character name and are accepted as
writes to the edit buffer.

== ACED

ACED occupies 23 bytes. Its name is `LM  8976AE` and its byte count is `00 21`, for a message of 41 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 21],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(23, fill: l_yellow)[23 bytes],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(7)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 33, name included]),
    (l_red, [ACED name]),
    (l_yellow, [the 23 ACED bytes]),
    (l_purple, [checksum, name included]),
  ),
  caption: [The ACED bulk],
) <fig-aced>

The 4 operators occupy the first 20 bytes in 4 blocks of 5 parameters.

#kfigure(
  ptable(
    columns: (auto, 1fr, auto, auto, auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*], [*OP4*], [*OP2*], [*OP3*], [*OP1*]),
    [`+0`], [Fixed Frequency `FIX`], [0-1], [0], [5], [10], [15],
    [`+1`], [Fixed Frequency Range `FIXRG`], [0-7, 255 Hz to 32 kHz], [1], [6], [11], [16],
    [`+2`], [Frequency Range Fine `FINE`], [0-15], [2], [7], [12], [17],
    [`+3`], [Operator Waveform `OSW`], [0-7], [3], [8], [13], [18],
    [`+4`], [Reserved], [—], [4], [9], [14], [19],
  ),
  caption: [The 5 parameters of an operator],
) <tab-aced-operator>

The bases are *0* for OP4, *5* for OP2, *10* for OP3 and *15* for OP1.

#let tq-aced-op-codes = ("FIX", "FIXRG", "FINE", "OSW", "—")

#figure(
  align(center, block(width: 62%, frame(
    bytefield(
      bpr: 40,
      byte-ruler(5),
      ..(0, 5, 10, 15).enumerate().map(((row, base)) => note(left, row: row)[#text(size: 7pt)[#base]]),
      ..tq-aced-op-codes.map(c => bytes(1, fill: l_green)[#c]),
      ..tq-aced-op-codes.map(c => bytes(1, fill: l_orange)[#c]),
      ..tq-aced-op-codes.map(c => bytes(1, fill: l_blue)[#c]),
      ..tq-aced-op-codes.map(c => bytes(1, fill: l_purple)[#c]),
    ),
    (l_green, [OP4, base 0]),
    (l_orange, [OP2, base 5]),
    (l_blue, [OP3, base 10]),
    (l_purple, [OP1, base 15]),
  ))),
  caption: [The 4 operator blocks],
)

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`20`], [Reverb Rate `REV`], [0-7, 0 off, 7 fixed],
    [`21`], [Foot Controller Pitch], [0-99],
    [`22`], [Foot Controller Amplitude], [0-99],
  ),
  caption: [The common parameters of the ACED block],
) <tab-aced-common>

== ACED2

ACED2 occupies 10 bytes. Its name is `LM  8023AE` and its byte count is `00 14`, for a message of 28 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 14],
      bytes(10, fill: l_red)[LM  8023AE],
      bytes(10, fill: l_yellow)[10 bytes],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(4)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 20, name included]),
    (l_red, [ACED2 name]),
    (l_yellow, [the 10 ACED2 bytes]),
    (l_purple, [checksum, name included]),
  ),
  caption: [The ACED2 bulk],
) <fig-aced2>

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`0`], [After Touch Pitch], [0-99],
    [`1`], [After Touch Amplitude], [0-99],
    [`2`], [After Touch Pitch Bias], [0-100, centre 50],
    [`3`], [After Touch EG Bias], [0-99],
    [`4-9`], [Reserved], [—],
  ),
  caption: [The ACED2 block],
) <tab-aced2>

The 4 values repeat the offsets 84 to 87 of the stored voice. A restore of the after touch settings
writes the ACED2 block; the stored voice keeps the same values in its own extension.

== Parameter change

The ACED parameters are written by a parameter change with the type 13.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[13],
      bytes(1, fill: l_purple)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [additional voice type]),
    (l_purple, [parameter number, value]),
  ),
  caption: [An ACED parameter change],
) <fig-aced-param>

The 23 bytes of the block cover the parameters 0 to 22. The instrument accepts the numbers up to 26 on
the same type; their role is not established, and this guide does not give them a name.

ACED2 has no parameter change: its 4 settings are written through the bulk.

== The response of a universal request

The ACED name returns the ACED block and then the VCED block. The ACED2 and EFEDS names return a chain
of blocks, in a fixed order that #cref(<chap-transfers>) gives. A tool that requests a composite name
reads the messages until the chain is complete.
