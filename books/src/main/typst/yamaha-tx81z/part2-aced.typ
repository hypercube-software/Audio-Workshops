#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("ACED block", l: "chap-aced")

ACED holds the voice parameters that the VCED format does not cover. It belongs to the TX-81z: a
DX21, a DX27 or a DX100 has no equivalent. The block travels as a bulk with format `7E` and the
10-character ASCII header `LM  8976AE`.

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
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 21],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(23, fill: l_payload)[23 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 33, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [parameters 0–22]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The ACED bulk],
)

The size is 33 on the wire, written `00 21`: the 10 characters of the header and the 23 bytes of the
block. The frame is 41 bytes. The manual prints `SCED` in its summary table; the object is ACED, with
the header `AE`.

== The operator block

The 4 operators occupy the first 20 bytes in 4 blocks of 5 parameters. The bases are 0 for OP4, 5
for OP3, 10 for OP2 and 15 for OP1, in the same operator order as the VCED block.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`+0`], [Fixed Frequency (`FIX`)], [0–1],
    [`+1`], [Fixed Frequency Range (`FIXRG`)], [0–7, 250 Hz to 32 kHz],
    [`+2`], [Frequency Range Fine (`FIN`)], [0–15],
    [`+3`], [Operator Waveform (`OSW`)], [0–7],
    [`+4`], [EG Shift (`SHFT`)], [0–3: 96, 48, 24, 12 dB],
  ),
  caption: [The 5 additional parameters of an operator],
)

The 4 parameters of the ACED block that the VCED format does not cover are the fixed frequency, its
range, the fine ratio and the waveform. The EG shift selects the dynamic range of the envelope.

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


== Parameter change

An ACED parameter is written by a parameter change with subgroup `11` and a parameter number from
0 to 22.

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
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 11]),
    (l_orange, [parameter 0–22]),
    (l_purple, [value]),
  ),
  caption: [An ACED parameter change],
)

The remote switch shares subgroup `11` with ACED. The parameter number distinguishes them: ACED
stops at 22 and the remote switch starts at 64. For instance, the fixed frequency of OP4 is enabled
on channel 1 by `F0 43 10 13 00 01 F7`.

== The ACED buffer and the VCED buffer

The 2 blocks form 1 voice. The instrument keeps 2 separate edit buffers:

- A VCED block received alone initialises the ACED buffer with its default values.
- An ACED block received alone leaves the VCED buffer as it is.

A backup therefore reads VCED and ACED in turn, and a restore writes the pair in the same order.
