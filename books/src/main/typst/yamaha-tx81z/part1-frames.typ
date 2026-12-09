#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

Every message of the TX-81z begins with the SysEx start and the Yamaha manufacturer ID `43`. The
third byte combines the message class with the basic channel. The rest of the message depends on
that class: a parameter change carries an address and a value, a bulk carries a size and a block, a
dump request carries the identifier of the block to send back.

== The message classes

The high nibble of the third byte selects the class, the low nibble selects the basic channel.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Byte 2*], [*Channel*], [*Role*]),
    [`CMD_PARM`], [`1n`], [`n` = 0–15], [Change 1 parameter of the edit buffer],
    [`CMD_BULK`], [`0n`], [`n` = 0–15], [Carry a complete block, as a write or as an answer],
    [`CMD_REQUEST`], [`2n`], [`n` = 0–15], [Ask the instrument for a block],
  ),
  caption: [The 3 message classes],
)

The basic channel is part of the address of the message. The instrument answers a dump request on
the channel where it receives it, and it ignores a message whose channel differs from its basic
channel. The device ID of the later Yamaha instruments has no equivalent here: this protocol has no
model byte and no separate device ID.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Item*], [*Value*], [*Meaning*]),
    [Manufacturer ID], [`43`], [Yamaha],
    [Model ID], [None], [The frames carry no model byte],
    [Device ID], [None], [The channel is carried by the class byte],
    [Identity request], [Not supported], [The parser accepts the manufacturer `43` only],
  ),
  caption: [The identifiers of the TX-81z],
)

== Parameter change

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
    (l_blue, [class and basic channel]),
    (l_green, [group and subgroup]),
    (l_orange, [parameter number]),
    (l_purple, [value]),
  ),
  caption: [`CMD_PARM`],
)

The group byte carries a 5-bit group in its bits 6–2 and a 2-bit subgroup in its bits 1–0. The
parameter number runs from 0 to 127, and the value occupies 1 byte. The system, effect, micro-tuning
and program change table parameters add a second byte, described in their chapters.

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

== Bulk data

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
    (l_blue, [class and basic channel]),
    (l_green, [format: 03 VCED, 04 VMEM, 7E blocks with an ASCII header]),
    (l_orange, [size, high bits then low bits]),
    (l_payload, [block content, ASCII header included]),
    (l_purple, [checksum]),
  ),
  caption: [`CMD_BULK`],
)

The size is a 14-bit value, high bits first: `size = (sh << 7) | sl`. It counts the content of the
block, the 10 ASCII characters of a named block included, so the VCED block of 93 bytes declares 93.
The block content follows, then the checksum and the SysEx end.

#encoding-figure(
  "00000001011101",
  (7, 7),
  value-label: [*93*],
  caption: [A 14-bit value and its 2 MIDI bytes],
)

== Dump request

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
    (l_blue, [class and basic channel]),
    (l_green, [format or 7E]),
    (l_orange, [object: 1 format byte or the 10-character ASCII header]),
  ),
  caption: [`CMD_REQUEST`],
)

A request carries no size and no checksum. The object is either a format byte (`03` for VCED, `04`
for VMEM) or the 10-character ASCII header of a named block. The answer is the corresponding bulk,
sent on the same channel.

== The 10 blocks

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Block*], [*Format*], [*ASCII header*], [*Data bytes*], [*Frame*]),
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
  caption: [The bulk blocks],
)

The data bytes include the 10 ASCII characters of a named block. A frame counts 6 header bytes, the
data bytes, the checksum and `F7`.

== The checksum

The checksum covers the data bytes of the block, the ASCII header included:

```text
checksum = (-(sum of the data bytes)) & 7F
```

It is reduced to 7 bits, then complemented. The `F0`, the manufacturer ID, the class byte, the
format, the 2 size bytes and the checksum itself are outside the sum. A received block is valid when
`(sum + checksum) & 7F` is 0.

For the octave micro-tuning table of 12 keys at 0, the header `LM  MCRTE0` sums to 4 modulo 128 and
the 24 zero bytes add nothing: `checksum = (-0x04) & 0x7F = 0x7C`. For the factory bank A in VMEM,
the 4096 bytes sum to 0x46 modulo 128 and the checksum is `0x3A`.

== Remote switch

The remote switch emulates the front keys. It uses the parameter change frame with subgroup `11`
and a parameter number from 64 to 75. The value `00` releases the key, `7F` presses it. #cref(<chap-addressing>)
lists the keys.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Parameter*], [*Key*], [*Role*]),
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

The instrument accepts the parameter numbers 64 to 75 only; a higher number is ignored.
