#import "../common/settings.typ": *
#import "lib.typ": *

#part("The voice")

#chapter("VCED block", l: "chap-vced")

VCED is the voice block of the family: 93 bytes, 1 byte per parameter. It travels in its own format
`03`, and the instrument accepts it as a write to the edit buffer.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, 0x50, 0x60),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[03],
      bytes(2, fill: l_green)[00 5D],
      bytes(93, fill: l_payload)[93 bytes],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(11)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [VCED format]),
    (l_green, [byte count 93]),
    (l_payload, [the 93 voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The VCED bulk],
) <fig-vced>

The byte count is 93, written `00 5D`. The message is 101 bytes.

The 93 bytes of the memory block split in 5 parts:

#figure(
  grid(
    columns: (13fr, 13fr, 13fr, 13fr, 41fr),
    stroke: 0.5pt,
    fill: (_, _) => l_payload,
    inset: 6pt,
    align: center + horizon,
    [OP4], [OP2], [OP3], [OP1], [common],
  ),
  caption: [The 93 bytes of a voice],
)

== The operator block

The 4 operators occupy the first 52 bytes in 4 blocks of 13 parameters. The order is OP4, OP2, OP3, OP1,
at the bases *0*, *13*, *26* and *39*.

#let tq-op-codes = ("AR", "D1R", "D2R", "RR", "D1L", "LS", "RS", "EBS", "AME", "KVS", "OUT", "CRS", "DET")

#figure(
  frame(
    bytefield(
      bpr: 104,
      byte-ruler(13),
      ..(0, 13, 26, 39).enumerate().map(((row, base)) => note(left, row: row)[#text(size: 7pt)[#base]]),
      ..tq-op-codes.map(c => bytes(1, fill: l_green)[#c]),
      ..tq-op-codes.map(c => bytes(1, fill: l_orange)[#c]),
      ..tq-op-codes.map(c => bytes(1, fill: l_blue)[#c]),
      ..tq-op-codes.map(c => bytes(1, fill: l_purple)[#c]),
    ),
    (l_green, [OP4, base 0]),
    (l_orange, [OP2, base 13]),
    (l_blue, [OP3, base 26]),
    (l_purple, [OP1, base 39]),
  ),
  caption: [The 4 operator blocks],
)

#kfigure(
  ptable(
    columns: (auto, 1fr, auto, auto, auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*], [*OP4*], [*OP2*], [*OP3*], [*OP1*]),
    [`+0`], [Attack Rate `AR`], [1-31], [0], [13], [26], [39],
    [`+1`], [Decay 1 Rate `D1R`], [0-31], [1], [14], [27], [40],
    [`+2`], [Decay 2 Rate `D2R`], [0-31], [2], [15], [28], [41],
    [`+3`], [Release Rate `RR`], [1-15], [3], [16], [29], [42],
    [`+4`], [Decay 1 Level `D1L`], [0-15], [4], [17], [30], [43],
    [`+5`], [Level Scaling `LS`], [0-99], [5], [18], [31], [44],
    [`+6`], [Rate Scaling `RS`], [0-3], [6], [19], [32], [45],
    [`+7`], [EG Bias Sensitivity `EBS`], [0-7], [7], [20], [33], [46],
    [`+8`], [Amplitude Modulation Enable `AME`], [0-1], [8], [21], [34], [47],
    [`+9`], [Key Velocity Sensitivity `KVS`], [0-7], [9], [22], [35], [48],
    [`+10`], [Output Level `OUT`], [0-99], [10], [23], [36], [49],
    [`+11`], [Coarse Ratio `CRS`], [0-63], [11], [24], [37], [50],
    [`+12`], [Detune `DET`], [0-6, centre 3], [12], [25], [38], [51],
  ),
  caption: [The 13 parameters of an operator],
) <tab-vced-operator>

== The common block

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`52`], [Algorithm `ALG`], [0-7],
    [`53`], [Feedback `FBL`], [0-7],
    [`54`], [LFO Speed `LFS`], [0-99],
    [`55`], [LFO Delay `LFD`], [0-99],
    [`56`], [Pitch Modulation Depth `PMD`], [0-99],
    [`57`], [Amplitude Modulation Depth `AMD`], [0-99],
    [`58`], [LFO Sync `SY`], [0-1],
    [`59`], [LFO Wave `LFW`], [0-3],
    [`60`], [Pitch Modulation Sensitivity `PMS`], [0-7],
    [`61`], [Amplitude Modulation Sensitivity `AMS`], [0-3],
    [`62`], [Transpose `TRPS`], [0-48, centre 24],
    [`63`], [Mono `MO`], [0-1],
    [`64`], [Pitch Bend Range `PBR`], [0-12],
    [`65`], [Portamento Mode `PM`], [0-1],
    [`66`], [Portamento Time `PORT`], [0-99],
    [`67`], [Foot Controller Volume], [0-99],
    [`68`], [Sustain `SU`], [0-1],
    [`69`], [Portamento `PO`], [0-1],
    [`70`], [Chorus `CH`], [0-1, set to 0],
    [`71`], [Modulation Wheel Pitch], [0-99],
    [`72`], [Modulation Wheel Amplitude], [0-99],
    [`73`], [Breath Control Pitch], [0-99],
    [`74`], [Breath Control Amplitude], [0-99],
    [`75`], [Breath Control Pitch Bias], [0-100, centre 50],
    [`76`], [Breath Control EG Bias], [0-99],
    [`77-86`], [Voice Name, characters 1-10], [32-127, ASCII],
    [`87`], [Pitch EG Rate 1 `PR1`], [0-99],
    [`88`], [Pitch EG Rate 2 `PR2`], [0-99],
    [`89`], [Pitch EG Rate 3 `PR3`], [0-99],
    [`90`], [Pitch EG Level 1 `PL1`], [0-99, centre 50],
    [`91`], [Pitch EG Level 2 `PL2`], [0-99],
    [`92`], [Pitch EG Level 3 `PL3`], [0-99],
  ),
  caption: [The common parameters of the VCED block],
) <tab-vced-common>

The block carries the parameters 0 to 92. The operator on/off switch is parameter 93: it exists only as
a parameter change, outside the block, and its 4 low bits select OP1 to OP4.

== Parameter change

A VCED parameter is written by a parameter change with the type 12 and a parameter number from 0 to 93.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[12],
      bytes(1, fill: l_purple)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [VOICE type]),
    (l_purple, [parameter 0-93, value]),
  ),
  caption: [A VCED parameter change],
) <fig-vced-param>

For instance, the attack rate of OP4 is set to 31 on channel 1 by `F0 43 10 12 00 1F F7`.

== The 2 destinations of the block

A VCED bulk written to the instrument replaces the edit buffer. A VCED request returns the edit buffer,
not a stored voice: the stored voices travel in the VMEM block of #cref(<chap-vmem>).

The instrument stores the edit buffer in a user voice when it receives `STORE`. The stored voice is
written in the 91-byte compressed form of the VMEM block, which #cref(<chap-vmem>) describes; the VCED
and VMEM formats are not interchangeable byte for byte.
