#import "../common/settings.typ": *
#import "lib.typ": *

#part("Transfers and compatibility")

#chapter("Block requests", l: "chap-requests")

A dump request asks the instrument for 1 block. It names the block by its format byte or by its ASCII
header, and the instrument answers with the corresponding bulk on the same channel.

== The frame

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(15).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [7E for a named block, or 03 / 04 for VCED / VMEM]),
    (l_red, [ASCII identifier, present on a named block only]),
  ),
  caption: [A dump request for a named block],
)

A named request is 15 bytes. A request for VCED or VMEM replaces the `7E` and the header by the
format byte, and the frame is 5 bytes.

The request carries neither size nor checksum. The answer is the bulk of the block, sent on the same
basic channel.

== The 10 requests

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*Request frame*], [*Answer*]),
    [VCED], [`F0 43 2n 03 F7`], [The voice edit buffer],
    [VMEM], [`F0 43 2n 04 F7`], [The 32 voices of the voice memory],
    [ACED], [`F0 43 2n 7E LM  8976AE F7`], [The additional voice parameters],
    [PCED], [`F0 43 2n 7E LM  8976PE F7`], [The performance edit buffer],
    [PMEM], [`F0 43 2n 7E LM  8976PM F7`], [The 32 performances],
    [System], [`F0 43 2n 7E LM  8976S0 F7`], [The system block],
    [Program table], [`F0 43 2n 7E LM  8976S1 F7`], [The program change table],
    [Effect], [`F0 43 2n 7E LM  8976S2 F7`], [The effect block],
    [Octave table], [`F0 43 2n 7E LM  MCRTE0 F7`], [The octave micro-tuning table],
    [Full table], [`F0 43 2n 7E LM  MCRTE1 F7`], [The full-keyboard micro-tuning table],
  ),
  caption: [The dump requests],
)

The 2 micro-tuning headers contain 2 spaces after `LM`: `LM  MCRTE0` and `LM  MCRTE1`, with the same
10-character width as the other headers.

== The ACED request

The request for the additional voice parameters uses the header `LM  8976AE`.

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(15).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_red, [ASCII identifier]),
  ),
  caption: [The ACED request],
)

The answer is the ACED bulk of 41 bytes. The header identifies the block; the request carries no
memory number and no size.

== No acknowledgement

The protocol has no acknowledgement. A dump request without an answer means 1 of 2 things:

- the basic channel of the request differs from the basic channel of the instrument;
- the SysEx reception is disabled (`SYSAVL` = 0).

The instrument sends no error message and no status byte.
