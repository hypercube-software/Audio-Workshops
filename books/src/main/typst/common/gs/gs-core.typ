// =============================================================================
// Reusable GS core chapter: the GS v1 (SC-55) subset implemented by Yamaha
// instruments in their GS mode (named TG300B in the Yamaha documentation).
//
// The CS1x and CS2x implement the same GS v1 baseline: GS Reset, 16 parts,
// the SC-55 drum sets and the GS normal voice banks. They do not answer GS
// RQ1 requests and their Data List documents no GS parameter block. The
// instrument-specific figures (voice count, bank table, entry and exit notes)
// come from a profile passed to `gs-core(profile)`: profile-cs1x.typ or
// profile-cs2x.typ. GS v1 SysEx parameters and channel messages live in
// gs-v1.typ; the [88] and [Pro] additions live in gs-sc88.typ and
// gs-sc88pro.typ.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#let gs-core(profile) = [
#chapter("GS Mode", l: "chap-gs-core")

The *GS mode* of the #profile.instrument-name is its compatibility mode for *Roland GS*, the
competing tone-generator format introduced by Roland in 1991. #profile.mode-name-note It is
the GS v1 baseline of the SC-55: 16 parts, #profile.normal-voice-count normal voices and 10 drum sets.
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

The *device number* byte is `1n`, where `n` is the device number of the #profile.instrument-name
from `0` to `15`; the example uses `10`. The *checksum* is the Roland 7-bit
complement over the address and the data, `ck = (0x80 - ((address + data) &
0x7F)) & 0x7F`. For `40 00 7F` and data `00`, the sum is `0x40 + 0x7F = 0xBF`,
`0xBF & 0x7F = 0x3F` and `0x80 - 0x3F = 0x41`. The full message is `F0 41 10 42
12 40 00 7F 00 41 F7`.

The GS standard asks for at least 50 ms between the GS Reset and the next
message. #profile.entry-note

== Scope of the #profile.instrument-name implementation

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Feature*], [#profile.instrument-name], [*Detail*]),
    ..profile.scope-rows.flatten(),
  ),
  caption: [The GS v1 subset of the #profile.instrument-name],
)

The #profile.instrument-name leaves GS mode with:

- `CMD_XG_ON` or `CMD_GM_ON`, to enter XG mode;
- a `CMD_PARAM` at `0x500006`, with data `01` for XG mode or `03` for Performance mode;
- the *PERFORMANCE* or *MULTI* button.

== Voice selection

In GS mode, Bank Select LSB is fixed to `00` and Bank Select MSB selects
the voice bank (the GS variation number). Program Change selects the voice
inside the bank, from 0 to 127. The #profile.instrument-name holds #profile.normal-voice-count normal voices across the
banks below.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Bank MSB*], [*Voices*], [*Content*]),
    ..profile.bank-rows.flatten(),
  ),
  caption: [The GS normal voice banks],
)

#profile.bank-note

== Drum sets

A drum part selects its drum set with Program Change; the bank is fixed. The
#profile.instrument-name has the 10 SC-55 drum sets.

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

#profile.drum-note

== Channel messages

#profile.channel-note
]
