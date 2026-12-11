#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("VMEM block", l: "chap-vmem")

VMEM is the stored form of 32 voices: 128 bytes per voice, of which 91 are used. The bulk carries 4096
bytes in format `04` and its message is 4104 bytes.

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
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(8)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [VMEM format]),
    (l_green, [fixed byte count]),
    (l_payload, [32 voices of 128 bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The VMEM bulk],
) <fig-vmem>

The byte count `20 00` is a fixed value of the format. It corresponds to 8192 in 14 bits, while the
payload is 4096 bytes: a tool keeps the field as it is and never recomputes it from the block.

The 128 bytes of a voice split in 4 parts:

#figure(
  grid(
    columns: (40fr, 33fr, 15fr, 40fr),
    stroke: 0.5pt,
    fill: (_, _) => l_payload,
    inset: 4pt,
    align: center + horizon,
    [operators], [common], [extension], [reserved],
  ),
  caption: [The 128 bytes of a voice],
)

== The operator block

Each operator occupies 10 bytes, in the order OP4, OP2, OP3, OP1, at the offsets *0*, *10*, *20* and
*30*.

#let tq-vmem-op-cells = (
  [AR], [D1R], [D2R], [RR], [D1L], [LS],
  [#text(size: 6pt)[AME/EBS/KVS]], [OUT], [CRS], [RS/DET],
)

#figure(
  frame(
    bytefield(
      bpr: 80,
      byte-ruler(10),
      ..(0, 10, 20, 30).enumerate().map(((row, base)) => note(left, row: row)[#text(size: 7pt)[#base]]),
      ..tq-vmem-op-cells.map(c => bytes(1, fill: l_green)[#c]),
      ..tq-vmem-op-cells.map(c => bytes(1, fill: l_orange)[#c]),
      ..tq-vmem-op-cells.map(c => bytes(1, fill: l_blue)[#c]),
      ..tq-vmem-op-cells.map(c => bytes(1, fill: l_purple)[#c]),
    ),
    (l_green, [OP4, base 0]),
    (l_orange, [OP2, base 10]),
    (l_blue, [OP3, base 20]),
    (l_purple, [OP1, base 30]),
  ),
  caption: [The 4 operator blocks],
)

#kfigure(
  ptable(
    columns: (auto, 1fr, auto, auto, auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*], [*OP4*], [*OP2*], [*OP3*], [*OP1*]),
    [`+0`], [Attack Rate `AR`], [4-0], [1-31], [0], [10], [20], [30],
    [`+1`], [Decay 1 Rate `D1R`], [4-0], [0-31], [1], [11], [21], [31],
    [`+2`], [Decay 2 Rate `D2R`], [4-0], [0-31], [2], [12], [22], [32],
    [`+3`], [Release Rate `RR`], [3-0], [0-15], [3], [13], [23], [33],
    [`+4`], [Decay 1 Level `D1L`], [3-0], [0-15], [4], [14], [24], [34],
    [`+5`], [Level Scaling `LS`], [6-0], [0-99], [5], [15], [25], [35],
    [`+6`], [`AME` / `EBS` / `KVS`], [6 / 5-3 / 2-0], [0-1 / 0-7 / 0-7], [6], [16], [26], [36],
    [`+7`], [Output Level `OUT`], [6-0], [0-99], [7], [17], [27], [37],
    [`+8`], [Coarse Ratio `CRS`], [5-0], [0-63], [8], [18], [28], [38],
    [`+9`], [`RS` / `DET`], [4-3 / 2-0], [0-3 / 0-6], [9], [19], [29], [39],
  ),
  caption: [The 10 bytes of an operator],
) <tab-vmem-operator>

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
      bits(3, fill: l_blue)[DET],
    ),
    (l_gray, [fixed 0]),
    (l_green, [RS (Rate Scaling)]),
    (l_blue, [DET (Detune)]),
  ))),
  caption: [The RS and DET fields],
)

== The common block

#kfigure(
  ptable(
    columns: (auto, 1fr, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*]),
    [`40`], [`SY` / `FBL` / `ALG`], [7 / 5-3 / 2-0], [0-1 / 0-7 / 0-7],
    [`41`], [LFO Speed `LFS`], [6-0], [0-99],
    [`42`], [LFO Delay `LFD`], [6-0], [0-99],
    [`43`], [Pitch Modulation Depth `PMD`], [6-0], [0-99],
    [`44`], [Amplitude Modulation Depth `AMD`], [6-0], [0-99],
    [`45`], [`PMS` / `AMS` / `LFW`], [6-4 / 3-2 / 1-0], [0-7 / 0-3 / 0-3],
    [`46`], [Transpose `TRPS`], [5-0], [0-48, centre 24],
    [`47`], [Pitch Bend Range `PBR`], [3-0], [0-12],
    [`48`], [`CH` / `MO` / `SU` / `PO` / `PM`], [4-0], [0-1 each],
    [`49`], [Portamento Time `PORT`], [6-0], [0-99],
    [`50`], [Foot Controller Volume], [6-0], [0-99],
    [`51`], [Modulation Wheel Pitch], [6-0], [0-99],
    [`52`], [Modulation Wheel Amplitude], [6-0], [0-99],
    [`53`], [Breath Control Pitch], [6-0], [0-99],
    [`54`], [Breath Control Amplitude], [6-0], [0-99],
    [`55`], [Breath Control Pitch Bias], [6-0], [0-100, centre 50],
    [`56`], [Breath Control EG Bias], [6-0], [0-99],
    [`57-66`], [Voice Name, characters 1-10], [6-0], [32-127, ASCII],
    [`67-72`], [`PR1`-`PR3` / `PL1`-`PL3`], [6-0], [0-99],
  ),
  caption: [The common bytes of a voice],
) <tab-vmem-common>

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_green)[SY],
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_blue)[FBL],
      bits(3, fill: l_orange)[ALG],
    ),
    (l_green, [SY (LFO Sync)]),
    (l_gray, [fixed 0]),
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
    (l_blue, [MO (Mono)]),
    (l_orange, [SU (Sustain)]),
    (l_purple, [PO (Portamento)]),
    (l_red, [PM (Portamento Mode)]),
  ))),
  caption: [The CH, MO, SU, PO and PM bits],
)

== The extension

The last part of the voice carries the additional parameters of the family.

#kfigure(
  ptable(
    columns: (auto, 1fr, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Operator*]),
    [`73-74`], [`EGSFT` / `FIX` / `FIXRG`], [—], [OP4],
    [`75-76`], [The same pair], [—], [OP2],
    [`77-78`], [The same pair], [—], [OP3],
    [`79-80`], [The same pair], [—], [OP1],
    [`81`], [Reverb Rate `REV`], [—], [0-1],
    [`82`], [Foot Controller Pitch], [—], [0-99],
    [`83`], [Foot Controller Amplitude], [—], [0-99],
    [`84`], [After Touch Pitch], [—], [0-99],
    [`85`], [After Touch Amplitude], [—], [0-99],
    [`86`], [After Touch Pitch Bias], [—], [0-100, centre 50],
    [`87`], [After Touch EG Bias], [—], [0-99],
    [`88-127`], [Reserved], [—], [—],
  ),
  caption: [The extension of a stored voice],
) <tab-vmem-extension>

The bytes 84 to 87 duplicate the after touch settings of the ACED2 block in the stored voice. The bytes
88 to 127 are reserved: a tool writes them as they are and does not depend on their value.

== The 91 useful bytes

The 128-byte record is 37 bytes larger than the 91 bytes the instrument uses. A voice read from the
memory carries values in the bytes 0 to 87; the bytes 88 to 127 are padding.

The 32 voices of the bulk are the user voices 0 to 31. A request returns them whatever the selected bank
and voice, and a bulk written to the instrument replaces them. The memory protect must be off for the
write.

== VCED and VMEM

The 2 formats describe the same voice with different layouts.

- VCED carries 1 byte per parameter, 93 bytes, and the operator order OP4, OP2, OP3, OP1.
- VMEM packs the fields, uses 91 bytes per voice, and stores the operators as OP4, OP2, OP3, OP1.

A conversion remaps each parameter. The VCED block carries the pitch envelope as 3 rates and 3 levels;
the VMEM block carries the same 6 bytes at the offsets 67 to 72.
