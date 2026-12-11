#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

The TX-81z exchanges Yamaha SysEx messages, and they all follow the same shape. The byte after the
manufacturer ID carries the command and the basic channel. The family has no
Device ID: the basic channel takes that role, and 2 TX-81z on the same bus need 2 different
channels.

#figure(
  frame(
    bytefield(
      bpr: 48,
      byte-ruler(6),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[cn],
      bytes(1, fill: l_green)[…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [command content]),
    (l_purple, [checksum, present in a bulk only]),
  ),
  caption: [The shape of a SysEx message],
)

== Commands

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Command*], [`cn`], [*Basic channel*], [*Role*]),
    [`CMD_PARAM`], [`1n`], [`n` = 0–15], [Change a parameter in the edit buffer],
    [`CMD_BULK`], [`0n`], [`n` = 0–15], [Carry a complete memory block, as a write or as an answer],
    [`CMD_REQUEST`], [`2n`], [`n` = 0–15], [Ask the instrument for a memory block],
  ),
  caption: [The 3 commands],
)

The instrument answers a dump request on its own channel, and it ignores a message whose channel
differs.

== `CMD_PARAM`

`CMD_PARAM` changes a parameter in the edit buffer.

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
      bytes(1, fill: l_green)[gr],
      bytes(1, fill: l_orange)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [group and subgroup]),
    (l_orange, [parameter number]),
    (l_purple, [value]),
  ),
  caption: [`CMD_PARAM`],
)

The *group* byte carries a 5-bit group in its bits 6–2 and a 2-bit subgroup in its bits 1–0.

#figure(
  frame(
    bytefield(
      bpr: 8,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [7], 1, [6], 2, [5], 3, [4], 4, [3], 5, [2], 6, [1], 7, [0],
      ),
      bits(1, fill: l_gray)[0],
      bits(5, fill: l_green)[group],
      bits(2, fill: l_orange)[subgroup],
    ),
    (l_gray, [fixed 0]),
    (l_green, [group]),
    (l_orange, [subgroup]),
  ),
  caption: [The *group* byte],
) The
parameter number runs from 0 to 127. The system, effect, micro-tuning and program change table
parameters add a second byte, described in their chapters.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Object*], [*Group*], [*Subgroup*], [*Parameters*]),
    [VCED], [`00100`], [`10`], [0–93],
    [ACED], [`00100`], [`11`], [0–22],
    [PCED], [`00100`], [`00`], [0–109],
    [Remote switch], [`00100`], [`11`], [64–75],
    [System, effect, micro-tuning, table], [`00100`], [`00`], [123–127 and a second byte],
  ),
  caption: [The groups and subgroups],
)

PCED shares subgroup `00` with the system parameters: the parameter number separates them, since
PCED stops at 109 and the system block starts at 123. ACED and the remote switch share subgroup
`11`, with disjoint ranges (0–22 against 64–75). The manual prints subgroup `11` for PCED; the
instrument uses subgroup `00`, and this guide follows the instrument.

== `CMD_BULK`

`CMD_BULK` carries a complete memory block, as a write or as an answer.

#figure(
  frame(
    bytefield(
      bpr: 80,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(10).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_green)[ff],
      bytes(2, fill: l_orange)[sh sl],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [format: 03 VCED, 04 VMEM, 7E memory blocks with an ASCII header]),
    (l_orange, [size, high bits then low bits]),
    (l_payload, [memory block content, ASCII header included]),
    (l_purple, [checksum]),
  ),
  caption: [`CMD_BULK`],
)

The size is a 14-bit value, high bits first: `size = (sh << 7) | sl`. It counts the content of the
block, a named memory block's 10 ASCII characters included, so the VCED block of 93 bytes declares 93.

#encoding-figure(
  "00000001011101",
  (7, 7),
  value-label: [*93*],
  caption: [A 14-bit value and its 2 MIDI bytes],
)

== `CMD_REQUEST`

`CMD_REQUEST` asks the instrument for a memory block.

#figure(
  frame(
    bytefield(
      bpr: 48,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_green)[ff],
      bytes(1, fill: l_orange)[obj…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [format or 7E]),
    (l_orange, [object: 1 format byte or the 10-character ASCII header]),
  ),
  caption: [`CMD_REQUEST`],
)

A request carries no size and no checksum. The answer is the corresponding bulk, sent on the same
channel.

== The 10 memory blocks

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Memory block*], [*Format*], [*ASCII header*], [*Size*], [*Length*]),
    [VCED], [`03`], [—], [93], [101],
    [VMEM], [`04`], [—], [4096], [4104],
    [ACED], [`7E`], [`LM  8976AE`], [33], [41],
    [PCED], [`7E`], [`LM  8976PE`], [120], [128],
    [PMEM], [`7E`], [`LM  8976PM`], [2442], [2450],
    [System], [`7E`], [`LM  8976S0`], [37], [45],
    [Program table], [`7E`], [`LM  8976S1`], [266], [274],
    [Effect], [`7E`], [`LM  8976S2`], [65], [73],
    [Octave micro-tuning], [`7E`], [`LM  MCRTE0`], [34], [42],
    [Full micro-tuning], [`7E`], [`LM  MCRTE1`], [266], [274],
  ),
  caption: [The memory blocks],
)

== The checksum

The checksum covers the memory block's data bytes, the ASCII header included:

#nonum[
  ```text
  checksum = (-(sum of the data bytes)) & 7F
  ```
]

It is reduced to 7 bits, then complemented. The `F0`, the manufacturer ID, the *command* byte, the
format, the 2 *size* bytes and the checksum itself are outside the sum. A received memory block is valid when
`(sum + checksum) & 7F` is 0.

The checksum follows the block's content: the sender computes it at each transfer, so 2 blocks
with the same content carry the same checksum, and a block written with other values carries another.

== Remote switch

The remote switch travels in `CMD_PARAM`, with subgroup `11` and the parameter numbers 64 to 75. The
value `00` releases the button, `7F` presses it; the instrument ignores the other parameter numbers.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Parameter*], [*Button*], [*Role*]),
    [64], [POWER ON], [Reset the instrument],
    [65], [STORE], [Store the edit buffer],
    [66], [UTILITY], [Open the utility menu],
    [67], [EDIT], [Enter edit mode],
    [68], [PLAY], [Enter play mode],
    [69], [PARAMETER −], [Previous parameter],
    [70], [PARAMETER +], [Next parameter],
    [71], [DATA ENTRY −], [Decrease the value],
    [72], [DATA ENTRY +], [Increase the value],
    [73], [MASTER VOLUME −], [Decrease the volume],
    [74], [MASTER VOLUME +], [Increase the volume],
    [75], [CURSOR], [Move the cursor],
  ),
  caption: [The remote switches],
)

