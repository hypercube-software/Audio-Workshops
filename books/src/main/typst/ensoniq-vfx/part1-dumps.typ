#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Bulk dumps", l: "chap-dumps")

A dump has no command byte: the type of the header identifies the content. The data is nibble-ised and the
message carries no checksum, so its size comes from the type alone.

The requests `CMD_QPROGRAM`, `CMD_QPRESET`, `CMD_QTRACKS`, `CMD_QALL`, `CMD_QPROGBANK` and `CMD_QPRESETBANK`
carry no payload. The `CMD_QALL` request returns 3 separate messages: `DMP_ALLPROG`, `DMP_ALLPRESET` and
`DMP_TRACKS`.

#cmd-figure(
  (bytes(2, fill: l_green)[cmd],),
  [Structure of a dump request],
  9,
  (l_green, [request command]),
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto),
    head([*Type*], [*Name*], [*Message*], [*Logical bytes*], [*Wire bytes*], [*Total*]),
    [`02`], [`DMP_PROGRAM`], [One Program], [530], [1060], [1067],
    [`03`], [`DMP_ALLPROG`], [All Programs], [60 × 530 = 31800], [63600], [63607],
    [`04`], [`DMP_PRESET`], [One Preset], [48], [96], [103],
    [`05`], [`DMP_ALLPRESET`], [All Presets], [20 × 48 = 960], [1920], [1927],
    [`06`], [`DMP_MULTISET`], [Multi-Set], [623], [1246], [1253],
    [`0B`], [`DMP_TRACKS`], [Track Parameters], [287], [574], [581],
  ),
  caption: [The dump types],
) <tab-dump-types>

The *total* counts the 6 header bytes and the final `F7` on top of the wire bytes.

== DMP_PROGRAM

The `DMP_PROGRAM` message, the manual's *One Program*, carries 530 logical bytes: 6 voices of 83 bytes and 32
global bytes. The structure is the subject of #cref(<chap-program>).

#msg-figure(
  [02],
  (bytes(2, fill: l_payload)[program data…],),
  [Structure of the `DMP_PROGRAM` message],
  9,
  (l_payload, [530 logical bytes, 1060 wire bytes, shown shortened]),
)

The `CMD_QPROGRAM` request returns this message. When the Compare LED is on, the answer carries the program of
the comparison buffer; a host that expects the stored program reads the name of the answer first.

In reception, the program is placed in the comparison buffer and overwrites its previous content. The buffer is
a separate copy: the stored program keeps its old values until the front panel writes the buffer to a slot.

== DMP_ALLPROG

The `DMP_ALLPROG` message, the manual's *All Programs*, carries the 60 programs of a bank, in the order of the
banks `0` to `9` and the sounds `0` to `5`. Each program keeps its 530 bytes, and the order of the message is
the order of the memory.

#msg-figure(
  [03],
  (bytes(2, fill: l_payload)[60 programs…],),
  [Structure of the `DMP_ALLPROG` message],
  9,
  (l_payload, [31800 logical bytes, 63600 wire bytes, shown shortened]),
)

The message is the answer to the `CMD_QPROGBANK` request and to the `CMD_QALL` request. A host sends it back to
replace a whole bank.

== DMP_PRESET

The `DMP_PRESET` message, the manual's *One Preset*, carries 48 logical bytes: 3 tracks, 3 status bytes and 1
effect block. The structure is the subject of #cref(<chap-preset>).

#msg-figure(
  [04],
  (bytes(2, fill: l_payload)[preset data…],),
  [Structure of the `DMP_PRESET` message],
  9,
  (l_payload, [48 logical bytes, 96 wire bytes, shown shortened]),
)

The `CMD_QPRESET` request returns this message.

In reception, the preset is placed in the preset buffer. The front panel writes the buffer to a slot.

== DMP_ALLPRESET

The `DMP_ALLPRESET` message, the manual's *All Presets*, carries the 20 presets of the internal memory, in the
order of the banks A and B. Each preset keeps its 48 bytes.

#msg-figure(
  [05],
  (bytes(2, fill: l_payload)[20 presets…],),
  [Structure of the `DMP_ALLPRESET` message],
  9,
  (l_payload, [960 logical bytes, 1920 wire bytes, shown shortened]),
)

The `CMD_QPRESETBANK` and `CMD_QALL` requests return this message.

== DMP_MULTISET

The `DMP_MULTISET` message, the manual's *Multi-Set*, is the older form of the multitimbral setup. It carries 623
logical bytes: 12 tracks of 50 bytes, 12 status bytes and 11 effect bytes.

#msg-figure(
  [06],
  (bytes(2, fill: l_payload)[12 tracks…],),
  [Structure of the `DMP_MULTISET` message],
  9,
  (l_payload, [623 logical bytes, 1246 wire bytes, shown shortened]),
)

Before OS 2.00, the `CMD_QTRACKS` request returned this message. From OS 2.00 the unit no longer transmits it.
It continues to accept it for compatibility, so a host may still send a `DMP_MULTISET` to a recent unit; the
unit answers the `CMD_QTRACKS` request with the shorter form.

== DMP_TRACKS

The `DMP_TRACKS` message, the manual's *Track Parameters*, is the form of the multitimbral setup used from OS
2.00. It carries 287 logical bytes: 12 tracks of 22 bytes, 12 status bytes and 11 effect bytes.

#msg-figure(
  [0B],
  (bytes(2, fill: l_payload)[12 tracks…],),
  [Structure of the `DMP_TRACKS` message],
  9,
  (l_payload, [287 logical bytes, 574 wire bytes, shown shortened]),
)

The `CMD_QTRACKS` and `CMD_QALL` requests return this message.

The manual gives 294 bytes for this message. The structure makes 287 bytes, so the message is 581 bytes and not
595. The detail is in #cref(<chap-tracks>).

== Sending a dump

A host that writes a dump follows 3 rules:

- Build the message with the type of the data, not with a command.
- Nibble-ise every data byte, from the first byte of the block to the last.
- End with `F7`, and keep the count of logical bytes exact.

A truncated block stays a valid message for the unit, which reads it as a shorter content. Compare the length of
a block with the table below before sending it.

#wireframe(
  (
    bytes(1, fill: l_gray)[F0],
    bytes(1, fill: l_gray)[0F],
    bytes(1, fill: l_gray)[05],
    bytes(1, fill: l_gray)[00],
    bytes(1, fill: l_blue)[ch],
    bytes(1, fill: l_orange)[tt],
    bytes(1, fill: l_payload)[data…],
    bytes(1, fill: l_gray)[F7],
  ),
  8,
  [The dump message],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [channel]),
  (l_orange, [type of the data]),
  (l_payload, [nibble-ised data]),
) <fig-dump-message>

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Data*], [*Message*], [*Type `tt`*], [*Data bytes*]),
    [Program], [`DMP_PROGRAM`], [`02`], [1060],
    [Program bank], [`DMP_ALLPROG`], [`03`], [63600],
    [Preset], [`DMP_PRESET`], [`04`], [96],
    [Preset bank], [`DMP_ALLPRESET`], [`05`], [1920],
    [Track Parameters], [`DMP_TRACKS`], [`0B`], [574],
  ),
  caption: [The type and the size of each dump],
) <tab-dump-messages>
