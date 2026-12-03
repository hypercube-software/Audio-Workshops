#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Bulk dumps and requests", l: "chap-bulk-dump")

A Bulk Dump carries a complete block: a sound, the 20 user sounds, a group, the 20 groups, the program change table,
the utility block or the LED state. The same command serves both directions: the instrument emits a dump as the answer
to a request, and receives a dump sent by a host.

== Frame

#figure(
  frame(
    bytefield(
      bpr: 104,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[mode],
      bytes(1, fill: l_green)[index],
      bytes(1, fill: l_orange)[sh],
      bytes(1, fill: l_orange)[sl],
      bytes(1, fill: l_payload)[data…],
      bytes(1, fill: l_red)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [type 1 and device ID]),
    (l_green, [bulk mode and its index]),
    (l_orange, [size of the data, 2 groups of 7 bits]),
    (l_payload, [data, 2 wire bytes per value]),
    (l_red, [checksum]),
  ),
  caption: [A Bulk Dump],
) <fig-bulk-dump>

The `index` byte is present in the modes `00` and `02` only, so the 2 following fields start at offset `0x07` in the
other modes. The size `(sh << 7) | sl` counts the wire bytes of the data: the checksum and `F7` sit outside it.

== The 8 modes

#figure(
    ptable(
        columns: (auto, auto, auto, auto, auto, auto),
        head([*Mode*], [*Block*], [*Index*], [*Logical bytes*], [*Size*], [*Direction*]),
        [`00`], [One Sound], [sound `0-97`], [138], [`02 14`], [both],
        [`01`], [All Sounds], [none], [2760], [`2B 10`], [both],
        [`02`], [One Group], [group `0-19`], [82], [`01 24`], [both],
        [`03`], [All Groups], [none], [1640], [`19 50`], [both],
        [`04`], [Program change table], [none], [128], [`02 00`], [both],
        [`05`], [Utility], [none], [7], [`00 0E`], [both],
        [`06`], [LEDs], [none], [4], [`00 08`], [emission only],
        [`07`], [Current group], [none], [82], [`01 24`], [emission only],
    ),
    caption: [The bulk modes of the EVS-1],
)

The modes `06` and `07` exist in one direction only: the instrument emits them as the answer to a request and ignores
a frame of this mode sent by a host.

== One Sound

#kfigure(
    ptable(
        columns: (auto, 1fr),
        head([*Element*], [*Content*]),
        [Frame], [`F0 00 20 08 01 1n 00 ss 02 14` then 276 wire bytes, then `ck F7`],
        [Index], [`ss`, the sound number `0-97`],
        [Payload], [138 logical bytes: the 10 name bytes, then the 128 parameter bytes],
        [Direction], [both; a received dump is refused, see below],
    ),
    caption: [The One Sound mode],
)

The sound dump begins with the name, at dump offset `0x00`, then the parameters, at dump offset `0x0A`.
#cref(<chap-sound-layout>) maps the 138 bytes.

The answer to a One Sound request for the sound 0 begins
`F0 00 20 08 01 10 00 00 02 14 04 0A 07 05 06 0D 07 00 02 00 04 02`, and its last bytes before the checksum are
`00 00 00 00 00 00`.

== All Sounds

#kfigure(
    ptable(
        columns: (auto, 1fr),
        head([*Element*], [*Content*]),
        [Frame], [`F0 00 20 08 01 1n 01 2B 10` then 5520 wire bytes, then `ck F7`],
        [Index], [none],
        [Payload], [20 records of 138 logical bytes, in the order of the sounds `0` to `19`],
        [Direction], [both],
    ),
    caption: [The All Sounds mode],
)

The block carries the 20 *user sounds* only. The 78 factory sounds come out through individual One Sound requests: a
request per sound, from `20` to `97`.

== One Group

#kfigure(
    ptable(
        columns: (auto, 1fr),
        head([*Element*], [*Content*]),
        [Frame], [`F0 00 20 08 01 1n 02 gg 01 24` then 164 wire bytes, then `ck F7`],
        [Index], [`gg`, the group number `0-19`],
        [Payload], [82 logical bytes, see #cref(<chap-groups>)],
        [Direction], [both],
    ),
    caption: [The One Group mode],
)

A group dump returns the *stored* group. The Current Group mode returns the group the instrument plays, with its
unsaved edits.

== All Groups

#kfigure(
    ptable(
        columns: (auto, 1fr),
        head([*Element*], [*Content*]),
        [Frame], [`F0 00 20 08 01 1n 03 19 50` then 3280 wire bytes, then `ck F7`],
        [Index], [none],
        [Payload], [20 records of 82 logical bytes, in the order of the groups `0` to `19`],
        [Direction], [both],
    ),
    caption: [The All Groups mode],
)

The size of this mode is `19 50`, that is 3280 wire bytes. The value `01 24` is the size of 1 group.

== The 4 small blocks

#figure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Mode*], [*Block*], [*Mode and size*], [*Content*]),
        [`04`], [Program change table], [`04 02 00`], [128 logical bytes, see #cref(<chap-program-change>)],
        [`05`], [Utility], [`05 00 0E`], [7 logical bytes, see #cref(<chap-utility>)],
        [`06`], [LEDs], [`06 00 08`], [4 logical bytes, see #cref(<chap-leds>)],
        [`07`], [Current group], [`07 01 24`], [82 logical bytes, as in a One Group dump],
    ),
    caption: [The 4 small bulk modes],
)

The 2 last modes are emission only. The LEDs block describes what the display shows; the Current Group block
describes the group the instrument plays.

== Requests

A Bulk Request asks for 1 block. It repeats the mode of the expected dump, with its index when the mode takes one:

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_green)[mode],
      bytes(1, fill: l_green)[index],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [type 2 and device ID]),
    (l_green, [bulk mode and its index]),
  ),
  caption: [A Bulk Request],
) <fig-bulk-request>

#figure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Block*], [*Frame*], [*Answer*]),
        [One Sound `ss`], [`F0 00 20 08 01 2n 00 ss F7`], [A One Sound dump],
        [All Sounds], [`F0 00 20 08 01 2n 01 F7`], [An All Sounds dump],
        [One Group `gg`], [`F0 00 20 08 01 2n 02 gg F7`], [A One Group dump],
        [All Groups], [`F0 00 20 08 01 2n 03 F7`], [An All Groups dump],
        [Program change table], [`F0 00 20 08 01 2n 04 F7`], [A Program change table dump],
        [Utility], [`F0 00 20 08 01 2n 05 F7`], [A Utility dump],
        [LEDs], [`F0 00 20 08 01 2n 06 F7`], [A LEDs dump],
        [Current group], [`F0 00 20 08 01 2n 07 F7`], [A Current Group dump],
    ),
    caption: [The 8 bulk requests],
)

A sound number above `97`, or a group number above `19`, leaves the request unanswered: the instrument sends neither a
dump nor an error frame.

== Receiving a dump

The answer to a dump sent by a host depends on the mode:

#figure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Mode received*], [*Result*], [*Error frame*]),
        [`00` One Sound], [Refused, the sound memory keeps its bytes], [`F0 00 20 08 01 40 00 F7`],
        [`02` One Group], [Ignored, the group memory keeps its bytes], [none],
        [`05` Utility], [Accepted, the 7 settings apply at once], [none],
    ),
    caption: [The result of a dump received by the instrument],
)

The refusal of a sound dump carries the error code `00`, whatever the *Memory Protect* utility field holds: a sound
dump is refused with the protection on and with the protection off. The frame itself is not at fault: a dump the
instrument has just emitted is refused the same way when it comes back, checksum included. A group dump is ignored
without a frame, and a dump whose checksum is wrong is ignored in the same silence.

The receive path is part of the protocol: the official editors of the instrument have Send Sound, Send All Sounds,
Send Group and Send All Groups commands. On the tested unit, those frames do not write.

#caveat[
    *Do not rely on a sound or a group dump to write the instrument.* A sound dump has written group bytes into the
    sound memory, at offset `0x12` of the record. A dump interpreted that way changes a sound, and the refusal above
    shows the reception path is not reliable. The Parameter Change of #cref(<chap-parameter-change>) is the write path
    of this protocol.
]
