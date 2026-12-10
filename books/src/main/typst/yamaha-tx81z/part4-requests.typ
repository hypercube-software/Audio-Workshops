#import "../common/settings.typ": *
#import "lib.typ": *

#part("Transfers and compatibility")

#chapter("Block requests", l: "chap-requests")

A dump request asks the instrument for a memory block. It names the memory block by its *format* byte or by its ASCII
header, and the instrument answers with the corresponding bulk on the same channel.

== The message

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
      bytes(10, fill: l_red)[#"LM  8976AE"],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [7E for a named memory block, or 03 / 04 for VCED / VMEM]),
    (l_red, [ASCII identifier, present on a named memory block only]),
  ),
  caption: [A dump request for a named memory block],
)

A named request is 15 bytes. A request for VCED or VMEM replaces the `7E` and the header by the *format* byte, and the message is 5 bytes.

The request carries neither size nor checksum. The answer is the memory block, sent as a bulk on the same
basic channel.

== The 10 requests

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Memory block*], [*Request message*], [*Answer*]),
    [VCED], [`F0 43 2n 03 F7`], [The voice edit buffer],
    [VMEM], [`F0 43 2n 04 F7`], [The voice memory's 32 voices],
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

== No acknowledgement

The protocol has no acknowledgement. A dump request without an answer means 1 of 2 things:

- The request's basic channel differs from the instrument's.
- The SysEx reception is disabled (`SYSAVL` = 0).

The instrument sends no error message and no status byte.
