#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Value encodings", l: "chap-encodings")

A MIDI data byte carries 7 bits, while the EVS-1 memory holds 8-bit values. The protocol reconciles the 2 with 3
rules:

- Every 8-bit value travels as 2 nibbles, the high one first.
- The size field of a Bulk Dump counts the bytes of the wire, not the logical values.
- The checksum covers the logical values, not the bytes of the wire.

The book calls a *logical byte* a value as the instrument stores it, and a *wire byte* one of the 7-bit bytes that
carry it in the frame.

== 2 nibbles per value

A logical byte `V` travels as 2 wire bytes, the high nibble first:

#kfigure(
    ptable(
        columns: 1,
        raw("first wire byte  = (V >> 4) & 0x0F\nsecond wire byte =  V       & 0x0F"),
    ),
    caption: [Encoding of 1 logical byte],
)

The letter `J` is the ASCII code `0x4A`, so it travels as `04 0A`. The sound 0 begins with
`04 0A 07 05 06 0D 07 00 02 00`, that is `4A 75 6D 70 20`, or `Jump`.

The same pair carries the value of a Parameter Change, in its `hh` and `ll` bytes, and each logical byte of every
Bulk Dump block. A reader recombines the 2 nibbles before it computes a checksum or compares a value.

== Block sizes

The *size* field of a Bulk Dump holds the number of wire bytes that follow it, checksum excluded. A block of `N`
logical bytes therefore announces `2 × N`, split into 2 groups of 7 bits: the high part `sh` and the low part `sl`,
read as `(sh << 7) | sl`.

#figure(
    ptable(
        columns: (auto, auto, auto, auto, 1fr),
        head([*Block*], [*Logical bytes*], [*Wire bytes*], [*Size field*], [*Mode*]),
        [Sound], [138], [276], [`02 14`], [`00`],
        [All sounds], [2760], [5520], [`2B 10`], [`01`],
        [Group], [82], [164], [`01 24`], [`02`],
        [All groups], [1640], [3280], [`19 50`], [`03`],
        [Program change table], [128], [256], [`02 00`], [`04`],
        [Utility], [7], [14], [`00 0E`], [`05`],
        [LEDs], [4], [8], [`00 08`], [`06`],
        [Current group], [82], [164], [`01 24`], [`07`],
    ),
    caption: [The size field of each bulk mode],
)

== Checksum

A Bulk Dump closes with 1 checksum byte:

#kfigure(
    ptable(
        columns: 1,
        raw("checksum = (sum of the logical bytes) & 0x7F"),
    ),
    caption: [Checksum rule],
)

The sum runs over the logical bytes, and the result keeps its low 7 bits. For the sound 0, the 138 logical bytes sum
to `0x2A88`, which keeps `0x08`; for the group 0, the 82 bytes sum to `0x0CD4`, which keeps `0x54`.

The wire bytes give another sum: a checksum computed over them never matches the transmitted one, because the sum of
the nibbles of a value differs from the value itself.

The 4 command types other than Bulk Dump carry no checksum: a Parameter Change, a Bulk Request, a Remote Buttons
frame and an Error frame end at their last argument.

A worked example is the utility block `06 00 FF 3F 00 01 00`: its 7 logical bytes sum to `0x145`, which keeps `0x45`
on 7 bits, and `45` is the last byte of the frame before `F7`.
