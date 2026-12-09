#import "../common/settings.typ": *
#import "lib.typ": *

#part("The voice")

#chapter("VCED block", l: "chap-vced")

VCED is the voice block of the family: 93 bytes, 1 byte per parameter. It travels in its own format
`03`, and the instrument accepts it as a write to the edit buffer.

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(marker: false, angle: 0deg, numbers: none, ..range(9).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten()),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[03],
      bytes(2, fill: l_green)[00 5D],
      bytes(1, fill: l_payload)[93 bytes…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and channel]),
    (l_orange, [VCED format]),
    (l_green, [byte count 93]),
    (l_payload, [the 93 voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The VCED bulk],
) <fig-vced>

The byte count is 93, written `00 5D`. The frame is 101 bytes.

== The operator block

The 4 operators occupy the first 52 bytes in 4 blocks of 13 parameters. The order is OP4, OP2, OP3, OP1,
at the bases 0, 13, 26 and 39.

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`+0`], [Attack Rate `AR`], [1-31],
    [`+1`], [Decay 1 Rate `D1R`], [0-31],
    [`+2`], [Decay 2 Rate `D2R`], [0-31],
    [`+3`], [Release Rate `RR`], [1-15],
    [`+4`], [Decay 1 Level `D1L`], [0-15],
    [`+5`], [Level Scaling `LS`], [0-99],
    [`+6`], [Rate Scaling `RS`], [0-3],
    [`+7`], [EG Bias Sensitivity `EBS`], [0-7],
    [`+8`], [Amplitude Modulation Enable `AME`], [0-1],
    [`+9`], [Key Velocity Sensitivity `KVS`], [0-7],
    [`+10`], [Output Level `OUT`], [0-99],
    [`+11`], [Coarse Ratio `CRS`], [0-63],
    [`+12`], [Detune `DET`], [0-6, centre 3],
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
    (l_blue, [class and channel]),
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
