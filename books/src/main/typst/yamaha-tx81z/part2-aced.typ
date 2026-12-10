#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("ACED block", l: "chap-aced")

ACED holds the voice parameters outside the VCED format. It belongs to the TX-81z: a
DX21, a DX27 or a DX100 has no equivalent. The memory block travels as a bulk with format `7E` and the
10-character ASCII header `LM  8976AE`.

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
      bytes(10, fill: l_red)[#"LM  8976AE"],
      bytes(16, fill: l_payload)[23 bytes],
      bytes(7, fill: l_payload)[ ],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(7)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [memory block format with an ASCII header]),
    (l_green, [size 33, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [parameters 0–22]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The ACED bulk],
)

The message is 41 bytes. The manual titles this bulk `SCED`; the parameters that it carries are the
ACED block, and the header is `AE`.

The 23 bytes of the memory block split in 5 parts:

#figure(
  grid(
    columns: (5fr, 5fr, 5fr, 5fr, 3fr),
    stroke: 0.5pt,
    fill: (_, _) => l_payload,
    inset: 6pt,
    align: center + horizon,
    [OP4], [OP3], [OP2], [OP1], [common],
  ),
  caption: [The 23 bytes of a voice extension],
)

== The operator block

The 4 operators occupy the first 20 bytes in 4 blocks of 5 parameters. The bases are *0* for OP4,
*5* for OP3, *10* for OP2 and *15* for OP1, in the same operator order as the VCED block.

#let aced-op-codes = ("FIX", "FIXRG", "FIN", "OSW", "SHFT")

#figure(
  align(center, block(width: 62%, frame(
    bytefield(
      bpr: 40,
      byte-ruler(5),
      ..(0, 5, 10, 15).enumerate().map(((row, base)) => note(left, row: row)[#text(size: 7pt)[#base]]),
      ..aced-op-codes.map(c => bytes(1, fill: l_green)[#c]),
      ..aced-op-codes.map(c => bytes(1, fill: l_blue)[#c]),
      ..aced-op-codes.map(c => bytes(1, fill: l_orange)[#c]),
      ..aced-op-codes.map(c => bytes(1, fill: l_purple)[#c]),
    ),
    (l_green, [OP4, base 0]),
    (l_blue, [OP3, base 5]),
    (l_orange, [OP2, base 10]),
    (l_purple, [OP1, base 15]),
  ))),
  caption: [The 4 operator blocks],
)

#figure(
  ptable(
    columns: (auto, 1fr, auto, auto, auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*], [*OP4*], [*OP3*], [*OP2*], [*OP1*]),
    [`+0`], [Fixed Frequency (`FIX`)], [0–1], [0], [5], [10], [15],
    [`+1`], [Fixed Frequency Range (`FIXRG`)], [0–7, 250 Hz to 32 kHz], [1], [6], [11], [16],
    [`+2`], [Frequency Range Fine (`FIN`)], [0–15], [2], [7], [12], [17],
    [`+3`], [Operator Waveform (`OSW`)], [0–7], [3], [8], [13], [18],
    [`+4`], [EG Shift (`SHFT`)], [0–3: 96, 48, 24, 12 dB], [4], [9], [14], [19],
  ),
  caption: [The 5 additional parameters of an operator],
)

The EG shift selects the envelope's dynamic range.

== The common parameters

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Parameter*], [*Name*], [*Range*]),
    [20], [Reverb Rate (`REV`)], [0–7, 0 off, 7 fast],
    [21], [Foot Controller Pitch], [0–99],
    [22], [Foot Controller Amplitude], [0–99],
  ),
  caption: [The common parameters of the ACED block],
)


== `CMD_PARAM`

`CMD_PARAM` writes an ACED parameter with subgroup `11` and a parameter number from 0 to 22.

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
      bytes(1, fill: l_green)[13],
      bytes(1, fill: l_orange)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [group 00100, subgroup 11]),
    (l_orange, [parameter 0–22]),
    (l_purple, [value]),
  ),
  caption: [`CMD_PARAM` for ACED],
)

The remote switch shares subgroup `11` with ACED. The parameter number distinguishes them: ACED
stops at 22 and the remote switch starts at 64. For instance, the fixed frequency of OP4 is enabled
on channel 0 by `F0 43 10 13 00 01 F7`.
