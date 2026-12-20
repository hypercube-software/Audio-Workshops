// =============================================================================
// Reusable GS core chapter: the GS v1 (SC-55) subset implemented by the Yamaha
// CS1x in its GS mode (named TG300B in the Yamaha documentation).
//
// The CS1x implements GS v1 (SC-55 map): GS Reset, 16 parts, 579 normal voices
// and the 10 SC-55 drum sets. It does not answer GS RQ1 requests and its Data
// List documents no GS parameter block. GS v1 SysEx parameters and channel
// messages live in gs-v1.typ; the [88] and [Pro] additions live in gs-sc88.typ
// and gs-sc88pro.typ. Those files are not included by the CS1x book.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("GS Mode", l: "chap-gs-core")

The *GS mode* of the CS1x is its compatibility mode for *Roland GS*, the
competing tone-generator format introduced by Roland in 1991. The Yamaha
documentation names it *TG300B*, after the GM-B mode of the Yamaha TG300. It is
the GS v1 baseline of the SC-55: 16 parts, 579 normal voices and 10 drum sets.
Later GS revisions are outside this mode.

== GS Reset

The message that enters GS mode is the Roland *GS Reset*. It is a Roland DT1
(Data Set 1) message: manufacturer ID `41`, model ID `42`, command `12`,
address `40 00 7F` and data `00`.

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[41],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_gray)[42],
      bytes(1, fill: l_orange)[12],
      bytes(3, fill: l_green)[40 00 7F],
      bytes(1, fill: l_payload)[00],
      bytes(1, fill: l_purple)[41],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 41, model ID 42, F7]),
    (l_blue, [1n device number n]),
    (l_orange, [12 DT1]),
    (l_green, [address 40 00 7F]),
    (l_payload, [data 00]),
    (l_purple, [checksum 41]),
  ),
  caption: [CMD_GS_ON, the Roland GS Reset],
)

The *device number* byte is `1n`, where `n` is the device number of the CS1x
from `0` to `15`; the example uses `10`. The *checksum* is the Roland 7-bit
complement over the address and the data, `ck = (0x80 - ((address + data) &
0x7F)) & 0x7F`. For `40 00 7F` and data `00`, the sum is `0x40 + 0x7F = 0xBF`,
`0xBF & 0x7F = 0x3F` and `0x80 - 0x3F = 0x41`. The full message is `F0 41 10 42
12 40 00 7F 00 41 F7`.

The GS standard asks for at least 50 ms between the GS Reset and the next
message. `CMD_GS_ON` is the Roland GS Reset of the CS1x special messages.

== Scope of the CS1x implementation

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Feature*], [*CS1x*], [*Detail*]),
    [GS version], [GS v1 / SC-55], [SC-55 voice map and 10 SC-55 drum sets],
    [Parts], [16], [16 MIDI channels in Multi mode],
    [Normal voices], [579], [GS variation banks],
    [Drum sets], [10], [PC 1 to 128, SC-55 map],
    [`CMD_GS_ON`], [accepted], [Enters GS mode],
    [GS RQ1 request], [no answer], [The CS1x sends no DT1 answer],
    [GS parameter blocks], [not documented], [The Data List gives GS Reset, Bank Select and the voice lists],
  ),
  caption: [The GS v1 subset of the CS1x],
)

The CS1x leaves GS mode with:

- `CMD_XG_ON` or `CMD_GM_ON`, to enter XG mode;
- a `CMD_PARAM` at `0x500006`, with data `01` for XG mode or `03` for Performance mode;
- the *PERFORMANCE* or *MULTI* button.

== Voice selection

In GS mode, Bank Select LSB is fixed to `00` and Bank Select MSB selects
the voice bank (the GS variation number). Program Change selects the voice
inside the bank, from 0 to 127. The CS1x holds 579 normal voices across the
banks below.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Bank MSB*], [*Voices*], [*Content*]),
    [`00`], [128], [Basic GS bank],
    [`01`], [50], [Variation bank],
    [`02`], [23], [Variation bank],
    [`03`], [15], [Variation bank],
    [`04`], [11], [Variation bank],
    [`05`], [9], [Variation bank],
    [`06`], [7], [Variation bank],
    [`07`], [3], [Variation bank],
    [`08`], [57], [Variation bank],
    [`09`], [17], [Variation bank],
    [`0A`], [5], [Variation bank],
    [`0B`], [2], [Variation bank],
    [`10`], [25], [Variation bank],
    [`11`], [5], [Variation bank],
    [`12`], [3], [Variation bank],
    [`13`], [2], [Variation bank],
    [`18`], [11], [Variation bank],
    [`19`], [2], [Variation bank],
    [`1A`], [1], [Variation bank],
    [`20`], [8], [Variation bank],
    [`21`], [1], [Variation bank],
    [`28`], [2], [Variation bank],
    [`7E`], [64], [Programs 1 to 64; programs 65 to 128 are No Sound],
    [`7F`], [128], [Basic GS bank],
  ),
  caption: [The GS normal voice banks],
)

The names and programs of the banks are in the CS1x Data List, pages 10 and
11. A new Bank Select takes effect at the next Program Change.

== Drum sets

A drum part selects its drum set with Program Change; the bank is fixed. The
CS1x has the 10 SC-55 drum sets.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Display*], [*Program Change*], [*Drum set*]),
    [1], [0], [Standard Kit],
    [9], [8], [Room Kit],
    [17], [16], [Power Kit],
    [25], [24], [Electro Kit],
    [26], [25], [Analog Kit],
    [33], [32], [Jazz Kit],
    [41], [40], [Brush Kit],
    [49], [48], [Orchestra Kit],
    [57], [56], [SFX Set],
    [128], [127], [C/M Kit],
  ),
  caption: [The GS drum sets],
)

The note assignments of the 10 kits are in the CS1x Data List, page 16. The
C/M Kit is the MT-32/CM-64 compatibility set of the SC-55 map.

== Channel messages

GS mode uses the MIDI channel messages of the CS1x MIDI Implementation
Chart. Bank Select MSB carries the GS variation number and Bank Select LSB is
fixed to `00`; Program Change selects the normal voice or the drum set. The CC,
NRPN and RPN messages of the instrument are listed in the Owner's Manual.
