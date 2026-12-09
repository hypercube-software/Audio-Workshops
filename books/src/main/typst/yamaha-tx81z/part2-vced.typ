#import "../common/settings.typ": *
#import "lib.typ": *

#part("The voice")

#chapter("VCED block", l: "chap-vced")

VCED is the voice block shared with the DX21, the DX27 and the DX100. It carries 93 bytes of
parameters, 1 byte per parameter, in the parameter order of the family. The block travels as a bulk
with format `03` and as a dump request with the same format byte.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[03],
      bytes(2, fill: l_green)[00 5D],
      bytes(93, fill: l_payload)[93 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [VCED format]),
    (l_green, [size 93]),
    (l_payload, [parameters 0–92]),
    (l_purple, [checksum]),
  ),
  caption: [The VCED bulk],
)

The size is 93, written `00 5D` on the wire. The frame is 101 bytes.

== The operator block

The 4 operators occupy the first 52 bytes in 4 blocks of 13 parameters. The bases are 0 for OP4, 13
for OP3, 26 for OP2 and 39 for OP1. The order of the block is therefore OP4, OP3, OP2, OP1, whereas
the VMEM block stores OP4, OP2, OP3, OP1.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`+0`], [Attack Rate (`AR`)], [0–31],
    [`+1`], [Decay 1 Rate (`D1R`)], [0–31],
    [`+2`], [Decay 2 Rate (`D2R`)], [0–31],
    [`+3`], [Release Rate (`RR`)], [1–15],
    [`+4`], [Decay 1 Level (`D1L`)], [0–15],
    [`+5`], [Level Scaling (`LS`)], [0–99],
    [`+6`], [Rate Scaling (`RS`)], [0–3],
    [`+7`], [EG Bias Sensitivity (`EBS`)], [0–7],
    [`+8`], [Amplitude Modulation Enable (`AME`)], [0–1],
    [`+9`], [Key Velocity Sensitivity (`KVS`)], [0–7],
    [`+10`], [Output Level (`OUT`)], [0–99],
    [`+11`], [Coarse Ratio (`CRS`)], [0–63],
    [`+12`], [Detune (`DET`)], [0–6, centre 3],
  ),
  caption: [The 13 parameters of an operator],
)

== The common block

The bytes 52 to 93 hold the parameters shared by the 4 operators.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Parameter*], [*Name*], [*Range*]),
    [52], [Algorithm (`ALG`)], [0–7],
    [53], [Feedback (`FBL`)], [0–7],
    [54], [LFO Speed], [0–99],
    [55], [LFO Delay], [0–99],
    [56], [Pitch Modulation Depth (`PMD`)], [0–99],
    [57], [Amplitude Modulation Depth (`AMD`)], [0–99],
    [58], [LFO Sync], [0–1],
    [59], [LFO Wave], [0–3],
    [60], [Pitch Modulation Sensitivity (`PMS`)], [0–7],
    [61], [Amplitude Modulation Sensitivity (`AMS`)], [0–3],
    [62], [Middle C], [0–48, centre 24],
    [63], [Poly/Mono], [0–1],
    [64], [Pitch Bend Range], [0–12],
    [65], [Portamento Mode], [0–1],
    [66], [Portamento Time], [0–99],
    [67], [Foot Control Volume], [0–99],
    [68], [Sustain], [0–1],
    [69], [Portamento], [0–1],
    [70], [Chorus], [0–1, set to 0],
    [71], [Modulation Wheel Pitch], [0–99],
    [72], [Modulation Wheel Amplitude], [0–99],
    [73], [Breath Control Pitch], [0–99],
    [74], [Breath Control Amplitude], [0–99],
    [75], [Breath Control Pitch Bias], [0–99, centre 50],
    [76], [Breath Control EG Bias], [0–99],
    [77–86], [Voice Name, characters 1–10], [32–127, ASCII],
    [87–92], [Unused], [—],
    [93], [Operator 4–1 On/Off], [0–15, 1 bit per operator],
  ),
  caption: [The common parameters of the VCED block],
)

The block of 93 data bytes carries parameters 0 to 92. Parameter 93, the operator on/off switch,
exists only as a parameter change: it is outside the bulk. The instrument stores parameters 0 to 86
and ignores 87 to 92.

== Parameter change

A VCED parameter is written by a parameter change with subgroup `10` and a parameter number from
0 to 93.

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
      bytes(1, fill: l_green)[12],
      bytes(1, fill: l_orange)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 10]),
    (l_orange, [parameter 0–93]),
    (l_purple, [value]),
  ),
  caption: [A VCED parameter change],
)

For instance, the attack rate of OP4 on channel 1 is written by `F0 43 10 12 00 1F F7`.

The VCED parameter numbers follow the block offsets of the 2 tables above: parameter 0 to 51 are the
4 operator blocks, parameter 52 to 93 the common block.
