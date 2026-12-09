#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Example frames", l: "chap-examples")

The frames below come from an EVS-1 running ROM OS v1.4, with the device ID filter off (OMNI). A host sends the
requests; the instrument answers each one with the corresponding dump. All offsets are frame offsets.

== Requests and answers

#figure(
    ptable(
        columns: (auto, auto),
        head([*Frame*], [*Bytes*]),
        [Utility request], [`F0 00 20 08 01 20 05 F7`],
        [Utility answer], [`F0 00 20 08 01 10 05 00 0E 00 06 00 00 0F 0F 03 0F 00 00 00 01 00 00 45 F7`],
        [LEDs request], [`F0 00 20 08 01 20 06 F7`],
        [LEDs answer], [`F0 00 20 08 01 10 06 00 08 01 00 00 06 00 00 03 0F 55 F7`],
        [Sound 0 request], [`F0 00 20 08 01 20 00 00 F7`],
        [Group 0 request], [`F0 00 20 08 01 20 02 00 F7`],
        [Program change table request], [`F0 00 20 08 01 20 04 F7`],
        [All sounds request], [`F0 00 20 08 01 20 01 F7`],
        [All groups request], [`F0 00 20 08 01 20 03 F7`],
        [Current group request], [`F0 00 20 08 01 20 07 F7`],
    ),
    caption: [The requests and the 2 short answers],
)

A dump is longer than a table row, so this guide shows its head and its tail:

#figure(
    ptable(
        columns: (auto, auto),
        head([*Frame*], [*Bytes*]),
        [Sound 0 answer, head],
          [`F0 00 20 08 01 10 00 00 02 14 04 0A 07 05 06 0D 07 00 02 00 04 02`],
        [Sound 0 answer, tail], [`… 00 00 00 00 00 00 08 F7`],
        [Group 0 answer, head],
          [`F0 00 20 08 01 10 02 00 01 24 00 00 00 01 00 02 00 03 00 04`],
        [Group 0 answer, tail], [`… 06 09 54 F7`],
        [Program change table answer, head],
          [`F0 00 20 08 01 10 04 02 00 00 00 00 01 00 02 00 03`],
    ),
    caption: [The heads and tails of the long answers],
)

The answer repeats the type `1` and the low nibble `0` of the request, then the mode and its index. The size field
follows: `02 14` for the sound 0, `01 24` for the group 0, `02 00` for the program change table.

== The utility block

The utility answer carries 14 wire bytes after its size, that is the 7 logical bytes `06 00 FF 3F 00 01 00`, and the
frame closes with the checksum `45`. Each logical byte is 1 setting:

- `06` is the controller change number.
- `00` turns the device ID filter off (OMNI).
- `FF` is the memory protection, on.
- `3F` is the MIDI filter: velocity, Program Change, controller, aftertouch, pitch bend and SysEx are received.
- `00` is the master tune.
- `01` is the pitch bend range, 1 semitone.
- `00` is the key mode, Ln1.

#cref(<chap-utility>) describes the 7 fields.

== The sound and group blocks

The answer to a One Sound request is 138 logical bytes, and it begins with the 20 wire bytes of the name, that is
`4A 75 6D 70 20 42 72 61 73 73`, or `Jump Brass`. The 128 parameter bytes follow, from dump offset `0x0A` to
`0x89`; #cref(<chap-sound-layout>) maps them.

The group 0 answer begins with the sound numbers of its 8 banks. The first wire bytes `00 00 00 01 00 02 00 03` are
the sounds `0`, `1`, `2` and `3`; the 8 channels follow at dump offset `0x08`.

== Writing a sound

A sound is written 1 byte at a time with Parameter Changes. The 2 frames below write the character `J` at the head of
the name of the sound 0, then the rate of the first step of Env1:

#figure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Target*], [*Value*], [*Frame*]),
        [Name, character 0], [`4A`], [`F0 00 20 08 01 00 00 00 04 0A F7`],
        [Env1 step 1 rate], [`40`], [`F0 00 20 08 01 00 14 00 04 00 F7`],
    ),
    caption: [2 Parameter Changes on the sound 0],
)

#cref(<chap-parameter-change>) gives the parameter numbers of each range, and #cref(<chap-sound-layout>) the parameter
offset of each field.
