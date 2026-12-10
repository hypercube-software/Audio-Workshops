#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Bulk transfers", l: "chap-transfers")

CMD_REQUEST asks the instrument for 1 block. It carries the identifier of the block, the memory
type and the memory number, and no size and no checksum. The answer is CMD_BULK with the same
identifier, with the requested memory.

== The request

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Name*], [*Data bytes*], [*Length*]),
    [Voice], [`0065VC`], [206], [240],
    [Drum voice], [`0065DR`], [675], [709],
    [Performance], [`0065PF`], [256], [290],
    [Multi], [`0065MU`], [254], [288],
    [Setup], [`0066SY`], [288], [322],
    [Sample], [`0040SA`], [Variable], [Variable],
  ),
  caption: [The bulk blocks],
)

The message is `L + 34` bytes: 32 header bytes, `L` data bytes, the checksum and `F7`.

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
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_red, [identifier and name]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
  ),
  caption: [CMD_REQUEST for a voice],
)

#figure(
  frame(
    bytefield(
      bpr: 248,
      byte-ruler(31),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[20]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(1, fill: l_red)[#vlabel[4C]],
      bytes(1, fill: l_red)[#vlabel[4D]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(6, fill: l_red)[0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[7F]],
      bytes(1, fill: l_purple)[#vlabel[00]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [command and device 0]),
    (l_orange, [bulk marker]),
    (l_red, [identifier LM  0065VC]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [edit buffer 7F/00]),
  ),
  caption: [CMD_REQUEST for the edit buffer],
)

The message is 31 bytes.

== The memory types

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Object*], [*`tt`*], [*`mm`*]),
    [Voice, INT1], [`00`], [0–62],
    [Voice, INT2], [`03`], [0–62],
    [Drum voice, INT1 or INT2], [`00` or `03`], [63],
    [Performance], [`00`], [0–63],
    [Multi], [`00`], [0–15],
    [Voice edit buffer], [`7F`], [0],
    [Drum edit buffer], [`7F`], [63],
    [Multi edit buffer], [`7F`], [0],
  ),
  caption: [The object addresses],
)


The answer repeats the identifier of CMD_REQUEST and the memory. For the drum edit buffer, the answer
carries `7F 00` in its header whatever the number of CMD_REQUEST; the identifier `0065DR` is the
discriminator.

== The answer

The instrument answers with CMD_BULK on the same device number, after a short delay. It sends no
acknowledgement and no error message. CMD_REQUEST without an answer means:

- the device number of CMD_REQUEST differs from the device number of the instrument;
- the SysEx reception is disabled;
- CMD_REQUEST reaches the instrument during a playback or a recording, when reception is suspended.

A memory number above the limit is clamped for CMD_BULK. The manual states that the limit value is
returned; a tool keeps the number within the range of the block.

== Reception

- The *bulk protect switch* of the setup bulk must be off to write a stored memory.
- The play mode of the sender and the receiver must match for CMD_PARAM, whereas CMD_BULK writes
  the addressed memory whatever the current mode.
- The instrument does not reject a block whose checksum is wrong. A tool verifies the checksum
  before it sends a block, and checks the block after a read.
- The receive buffer holds the largest blocks: 709 bytes for the drum voice and 322 for the setup.
