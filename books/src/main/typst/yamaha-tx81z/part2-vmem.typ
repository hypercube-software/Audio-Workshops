#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("VMEM block", l: "chap-vmem")

VMEM is the native image of a voice: 128 bytes per voice, packed as bit fields. One bulk carries the
32 voices of the voice memory, i.e. 4096 bytes. It travels with format `04`.

#figure(
  frame(
    bytefield(
      bpr: 80,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(10).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[04],
      bytes(2, fill: l_green)[20 00],
      bytes(2, fill: l_payload)[4096 bytes…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [VMEM format]),
    (l_green, [size 4096, high bits then low bits]),
    (l_payload, [32 voices of 128 bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The VMEM bulk],
)

The size 4096 is written `20 00`, not `10 00`: the 2 bytes carry 7 bits each.

== The operator block

Each operator occupies 10 bytes. The 4 blocks are stored in the order OP4, OP2, OP3, OP1, at the
offsets 0, 10, 20 and 30. This order differs from the operator order of the VCED block.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*]),
    [`+0`], [`AR`], [4–0], [0–31],
    [`+1`], [`D1R`], [4–0], [0–31],
    [`+2`], [`D2R`], [4–0], [0–31],
    [`+3`], [`RR`], [3–0], [0–15],
    [`+4`], [`D1L`], [3–0], [0–15],
    [`+5`], [`LS`], [6–0], [0–99],
    [`+6`], [`AME` / `EBS` / `KVS`], [6 / 5–3 / 2–0], [0–1 / 0–7 / 0–7],
    [`+7`], [`OUT`], [6–0], [0–99],
    [`+8`], [Frequency], [5–0], [0–63],
    [`+9`], [`RS` / `DBT`], [4–3 / 2–0], [0–3 / 0–6],
  ),
  caption: [The 10 bytes of an operator],
)

The frequency byte of the block is the coarse ratio. The detune `DBT` replaces the `DET` field of
the VCED block, with the same range and the same centre.

== The common block

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*]),
    [40], [`SY` / `FBL` / `ALG`], [6 / 5–3 / 2–0], [0–1 / 0–7 / 0–7],
    [41], [LFO Speed `LFS`], [6–0], [0–99],
    [42], [LFO Delay `LFD`], [6–0], [0–99],
    [43], [`PMD`], [6–0], [0–99],
    [44], [`AMD`], [6–0], [0–99],
    [45], [`PMS` / `AMS` / `LFW`], [6–4 / 3–2 / 1–0], [0–7 / 0–3 / 0–3],
    [46], [Transpose `TRPS`], [5–0], [0–48],
    [47], [Pitch Bend Range `PBR`], [3–0], [0–12],
    [48], [`CH` / `MO` / `SU` / `PO` / `PM`], [4 / 3 / 2 / 1 / 0], [0–1 each],
    [49], [Portamento Time `PORT`], [6–0], [0–99],
    [50], [Foot Control Volume], [6–0], [0–99],
    [51], [Modulation Wheel Pitch], [6–0], [0–99],
    [52], [Modulation Wheel Amplitude], [6–0], [0–99],
    [53], [Breath Control Pitch], [6–0], [0–99],
    [54], [Breath Control Amplitude], [6–0], [0–99],
    [55], [Breath Control Pitch Bias], [6–0], [0–99],
    [56], [Breath Control EG Bias], [6–0], [0–99],
    [57–66], [Voice Name, characters 1–10], [6–0], [32–127, ASCII],
    [67–72], [`PR1`–`PR3` / `PL1`–`PL3`], [6–0], [0–99],
  ),
  caption: [The common bytes of a voice],
)

Byte 40 carries the LFO sync in bit 6, the feedback in bits 5–3 and the algorithm in bits 2–0. Bit 7
is 0. The 6 bytes 67 to 72 hold the pitch envelope of the DX21 family; the TX-81z stores them but its
own pitch envelope is the common EG of the block.

== The additional voice extension

The last part of the block holds the ACED parameters, in the same operator order OP4, OP2, OP3, OP1.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Operator*]),
    [73], [`EGSFT` / `FIX` / `FIXRG`], [5–4 / 3 / 2–0], [OP4],
    [74], [`OPW` / `FINE`], [6–4 / 3–0], [OP4],
    [75–76], [The same pair], [—], [OP2],
    [77–78], [The same pair], [—], [OP3],
    [79–80], [The same pair], [—], [OP1],
    [81], [Reverb Rate `REV`], [2–0], [0–7],
    [82], [Foot Controller Pitch], [6–0], [0–99],
    [83], [Foot Controller Amplitude], [6–0], [0–99],
  ),
  caption: [The additional voice extension],
)

The bytes 84 to 127 are zero in the factory dumps; their role is not documented. The factory voices
use `PR1`–`PR3` = 99 and `PL1`–`PL3` = 50.

== The stored voice

The instrument keeps 78 bytes per voice when it receives a VMEM block: bytes 0 to 66 and 73 to 83.
The pitch envelope bytes 67 to 72 and the padding 84 to 127 are not retained. A voice read back from
the instrument therefore carries zeros in those positions, whatever the block that was written.

== VCED and VMEM

The 2 formats describe the same voice with different layouts.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*Size*], [*Use*]),
    [VCED], [93 bytes], [1 voice, 1 byte per parameter, shared with the DX21 family],
    [VMEM], [128 bytes], [The voice memory, 32 voices, bit fields],
  ),
  caption: [The 2 voice formats],
)


The 2 formats are not interchangeable byte for byte. VCED carries 1 byte per parameter and keeps the
operator order OP4, OP3, OP2, OP1; VMEM packs the fields and stores the operators as OP4, OP2, OP3,
OP1. A tool that converts 1 format into the other remaps every parameter.
