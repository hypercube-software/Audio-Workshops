#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("VMEM block", l: "chap-vmem")

VMEM is a voice's native image: 128 bytes per voice, packed as bit fields. 1 bulk carries the voice
memory's 32 voices, i.e. 4096 bytes. It travels with format `04`.
#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, 0x1000),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[04],
      bytes(2, fill: l_green)[20 00],
      bytes(10, fill: l_payload)[ ],
      bytes(48, fill: l_payload)[… 4096 bytes …],
      bytes(6, fill: l_payload)[ ],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(8)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [VMEM format]),
    (l_green, [size 4096, high bits then low bits]),
    (l_payload, [32 voices of 128 bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The VMEM bulk],
)

The size 4096 is written `20 00`, not `10 00`: the 2 bytes carry 7 bits each.

The 128 bytes of a voice split in 4 parts:

#figure(
  grid(
    columns: (40fr, 33fr, 11fr, 44fr),
    stroke: 0.5pt,
    fill: (_, _) => l_payload,
    inset: 6pt,
    align: center + horizon,
    [operators], [common], [ACED], [padding],
  ),
  caption: [The 128 bytes of a voice],
)

== The operator block

Each operator occupies 10 bytes. The 4 blocks are stored in the order OP4, OP2, OP3, OP1, at the
offsets *0*, *10*, *20* and *30*. This order differs from the VCED block's operator order.

#let vmem-op-cells = (
  [AR], [D1R], [D2R], [RR], [D1L], [LS],
  [#text(size: 6pt)[AME/EBS/KVS]], [OUT], [FREQ], [RS/DBT],
)

#figure(
  frame(
    bytefield(
      bpr: 80,
      byte-ruler(10),
      ..(0, 10, 20, 30).enumerate().map(((row, base)) => note(left, row: row)[#text(size: 7pt)[#base]]),
      ..vmem-op-cells.map(c => bytes(1, fill: l_green)[#c]),
      ..vmem-op-cells.map(c => bytes(1, fill: l_orange)[#c]),
      ..vmem-op-cells.map(c => bytes(1, fill: l_blue)[#c]),
      ..vmem-op-cells.map(c => bytes(1, fill: l_purple)[#c]),
    ),
    (l_green, [OP4, base 0]),
    (l_orange, [OP2, base 10]),
    (l_blue, [OP3, base 20]),
    (l_purple, [OP1, base 30]),
  ),
  caption: [The 4 operator blocks],
)

#figure(
  ptable(
    columns: (auto, 1fr, auto, auto, auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*], [*OP4*], [*OP2*], [*OP3*], [*OP1*]),
    [`+0`], [`AR`], [4–0], [0–31], [0], [10], [20], [30],
    [`+1`], [`D1R`], [4–0], [0–31], [1], [11], [21], [31],
    [`+2`], [`D2R`], [4–0], [0–31], [2], [12], [22], [32],
    [`+3`], [`RR`], [3–0], [0–15], [3], [13], [23], [33],
    [`+4`], [`D1L`], [3–0], [0–15], [4], [14], [24], [34],
    [`+5`], [`LS`], [6–0], [0–99], [5], [15], [25], [35],
    [`+6`], [`AME` / `EBS` / `KVS`], [6 / 5–3 / 2–0], [0–1 / 0–7 / 0–7], [6], [16], [26], [36],
    [`+7`], [`OUT`], [6–0], [0–99], [7], [17], [27], [37],
    [`+8`], [Frequency], [5–0], [0–63], [8], [18], [28], [38],
    [`+9`], [`RS` / `DBT`], [4–3 / 2–0], [0–3 / 0–6], [9], [19], [29], [39],
  ),
  caption: [The 10 bytes of an operator],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(1, fill: l_green)[AME],
      bits(3, fill: l_blue)[EBS],
      bits(3, fill: l_orange)[KVS],
    ),
    (l_gray, [fixed 0]),
    (l_green, [AME (Amplitude Modulation Enable)]),
    (l_blue, [EBS (EG Bias Sensitivity)]),
    (l_orange, [KVS (Key Velocity Sensitivity)]),
  ))),
  caption: [The AME, EBS and KVS fields],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(3, fill: l_gray)[0],
      bits(2, fill: l_green)[RS],
      bits(3, fill: l_blue)[DBT],
    ),
    (l_gray, [fixed 0]),
    (l_green, [RS (Rate Scaling)]),
    (l_blue, [DBT (Detune)]),
  ))),
  caption: [The RS and DBT fields],
)

The memory block's *frequency* byte is the coarse ratio. The detune `DBT` replaces `DET` in the VCED block,
with the same range and the same centre.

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

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(1, fill: l_green)[SY],
      bits(3, fill: l_blue)[FBL],
      bits(3, fill: l_orange)[ALG],
    ),
    (l_gray, [fixed 0]),
    (l_green, [SY (LFO Sync)]),
    (l_blue, [FBL (Feedback)]),
    (l_orange, [ALG (Algorithm)]),
  ))),
  caption: [The SY, FBL and ALG fields],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_green)[PMS],
      bits(2, fill: l_blue)[AMS],
      bits(2, fill: l_orange)[LFW],
    ),
    (l_gray, [fixed 0]),
    (l_green, [PMS (Pitch Modulation Sensitivity)]),
    (l_blue, [AMS (Amplitude Modulation Sensitivity)]),
    (l_orange, [LFW (LFO Waveform)]),
  ))),
  caption: [The PMS, AMS and LFW fields],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(3, fill: l_gray)[0],
      bits(1, fill: l_green)[CH],
      bits(1, fill: l_blue)[MO],
      bits(1, fill: l_orange)[SU],
      bits(1, fill: l_purple)[PO],
      bits(1, fill: l_red)[PM],
    ),
    (l_gray, [fixed 0]),
    (l_green, [CH (Chorus)]),
    (l_blue, [MO (Poly/Mono)]),
    (l_orange, [SU (Sustain)]),
    (l_purple, [PO (Portamento)]),
    (l_red, [PM (Portamento Mode)]),
  ))),
  caption: [The CH, MO, SU, PO and PM bits],
)

The 6 bytes 67 to 72 hold the DX21 family pitch envelope; the TX-81z stores them but its
own pitch envelope is the memory block's common EG.

== The additional voice extension

The memory block's last part holds the ACED parameters, in the same operator order OP4, OP2, OP3, OP1.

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

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(2, fill: l_gray)[0],
      bits(2, fill: l_green)[EGSFT],
      bits(1, fill: l_blue)[FIX],
      bits(3, fill: l_orange)[FIXRG],
    ),
    (l_gray, [fixed 0]),
    (l_green, [EGSFT (EG Shift)]),
    (l_blue, [FIX (Fixed Frequency)]),
    (l_orange, [FIXRG (Fixed Frequency Range)]),
  ))),
  caption: [The EGSFT, FIX and FIXRG fields],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_green)[OPW],
      bits(4, fill: l_blue)[FINE],
    ),
    (l_gray, [fixed 0]),
    (l_green, [OPW (Operator Waveform)]),
    (l_blue, [FINE (Frequency Range Fine)]),
  ))),
  caption: [The OPW and FINE fields],
)

The bytes 84 to 127 are zero in the factory dumps. The factory voices
use `PR1`–`PR3` = 99 and `PL1`–`PL3` = 50.

== The stored voice

The instrument keeps 78 bytes per voice when it receives a VMEM block: bytes 0 to 66 and 73 to 83.
It drops the pitch envelope of bytes 67 to 72 and the padding of bytes 84 to 127. A voice read back
from the instrument therefore carries zeros in those positions, whatever memory block was written.

== VCED and VMEM

The 2 formats describe the same voice with different data layouts.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Memory block*], [*Size*], [*Use*]),
    [VCED], [93 bytes], [1 voice, 1 byte per parameter, shared with the DX21 family],
    [VMEM], [128 bytes], [The voice memory, 32 voices, bit fields],
  ),
  caption: [The 2 voice formats],
)


The 2 formats are not interchangeable byte for byte. VCED carries 1 byte per parameter and keeps the
operator order OP4, OP3, OP2, OP1; VMEM packs the fields and stores the operators as OP4, OP2, OP3,
OP1. A tool that converts between the 2 formats remaps every parameter.
