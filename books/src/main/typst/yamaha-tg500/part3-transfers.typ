#import "../common/settings.typ": *
#import "lib.typ": *

#part("Bulk transfers")

#chapter("Bulk transfers", l: "chap-transfers")

A bulk request asks the instrument for 1 block. It carries the identifier of the block, the memory
type and the memory number, and no size and no checksum. The answer is a bulk dump of the same
identifier, with the requested memory.

== The requests

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Name*], [*Data bytes*], [*Frame*]),
    [Normal voice], [`0065VC`], [206], [240],
    [Drum voice], [`0065DR`], [675], [709],
    [Performance], [`0065PF`], [256], [290],
    [Multi], [`0065MU`], [254], [288],
    [Setup], [`0066SY`], [288], [322],
    [Sample], [`0040SA`], [Variable], [Variable],
  ),
  caption: [The bulk blocks],
)

The frame is `L + 34` bytes: 32 header bytes, `L` data bytes, the checksum and `F7`.

#figure(
  frame(
    bytefield(
      bpr: 248,
      byte-ruler(31),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[2n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(10, fill: l_red)[LM  0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [request and device number]),
    (l_orange, [bulk marker]),
    (l_red, [identifier and name]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
  ),
  caption: [A request for a normal voice],
)

The request for the normal voice 0 of INT1 is 31 bytes:
`F0 43 20 7A 4C 4D 20 20 30 30 36 35 56 43 00 00 00 00 00 00
00 00 00 00 00 00 00 00 00 00 00 00 00 00 7F 00 F7`, with the device number 0 and the memory
`7F/00` for the edit buffer.

== The memory types of a request

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Object*], [*`tt`*], [*`mm`*]),
    [Normal voice, INT1], [`00`], [0–62],
    [Normal voice, INT2], [`03`], [0–62],
    [Drum voice, INT1 or INT2], [`00` or `03`], [63],
    [Performance], [`00`], [0–63],
    [Multi], [`00`], [0–15],
    [Normal-voice edit buffer], [`7F`], [0],
    [Drum edit buffer], [`7F`], [63],
    [Multi edit buffer], [`7F`], [0],
  ),
  caption: [The object addresses],
)


The answer repeats the identifier of the request and the memory. For the drum edit buffer, the answer
carries `7F 00` in its header whatever the number of the request; the identifier `0065DR` is the
discriminator.

== The response to a request

The instrument answers with a bulk dump on the same device number, after a short delay. It sends no
acknowledgement and no error message. A request without an answer means:

- the device number of the request differs from the device number of the instrument;
- the SysEx reception is disabled;
- the request reaches the instrument during a playback or a recording, when reception is suspended.

A memory number above the limit is clamped for a dump. The manual states that the limit value is
returned; a tool keeps the number within the range of the block.

== Reception of a bulk

- The *bulk protect switch* of the Setup must be off to write a stored memory.
- The play mode of the sender and the receiver must match for the parameter changes; a bulk writes
  the addressed memory whatever the current mode.
- The instrument does not reject a block whose checksum is wrong. A tool verifies the checksum
  before it sends a block, and checks the block after a read.
- The receive buffer holds the largest blocks: 709 bytes for the drum voice and 322 for the setup.

== The Sample Dump Standard

The instrument receives and transmits the Sample Dump Standard of MIDI, with the sample number on 2
bytes, least significant first. The sample numbers go from 0 to 31; a higher number is clamped to 31.

#figure(
  ptable(
    columns: (auto, auto),
    head([*Message*], [*Frame*]),
    [Dump Request], [`F0 7E cc 03 ss ss F7`],
    [ACK], [`F0 7E cc 7F pp F7`],
    [NAK], [`F0 7E cc 7E pp F7`],
    [Cancel], [`F0 7E cc 7D pp F7`],
    [Wait], [`F0 7E cc 7C pp F7`],
    [Data Packet], [`F0 7E cc 02 kk` and 120 bytes and `ll` and `F7`],
    [Dump Header], [`F0 7E cc 01 ss ss ee ff ff ff gg gg gg hh hh hh ii ii ii jj F7`],
  ),
  caption: [The Sample Dump Standard messages],
)

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Field*], [*Role*]),
    [`cc`], [Channel],
    [`ss ss`], [Sample number, least significant first],
    [`ee`], [Sample format, 8 or 16 bits],
    [`ff ff ff`], [Sample period, least significant first],
    [`gg gg gg`], [Length, least significant first],
    [`hh hh hh`], [Loop start, least significant first],
    [`ii ii ii`], [Loop end, least significant first],
    [`jj`], [Loop type: 0 normal, 1 alternating, `7F` off],
  ),
  caption: [The fields of the dump header],
)


A data packet carries the packet number `kk` and a checksum `ll` that is the XOR of `7E`, `cc`, `02`,
`kk` and the 120 data bytes.

== The sample bulk

The sample is also available as the bulk `0040SA`, in the format of the SY99. Its size depends on the
sample. The memory number runs from 0 to 31, and the identifier follows the same checksum rule as the
other bulks.

The wave RAM receives the samples of the slot WAVEFORM2 or of the Sample Dump. The samples loaded
there are B waves.
