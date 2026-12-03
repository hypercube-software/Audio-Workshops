#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Program change table", l: "chap-program-change")

The EVS-1 has no bank select. A MIDI program change is resolved by a table of 128 bytes, which maps every program
number to a sound or to a group.

#kfigure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Offset*], [*Program*], [*Size*], [*Content*]),
        [`00`], [`0`], [1], [Entry for the program `0`, which also serves as the header of the table],
        [`01` to `7F`], [`1` to `127`], [127], [Entries for the programs `1` to `127`],
    ),
    caption: [The 128 bytes of the program change table],
)

== The entry

An entry is 1 logical byte:

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Bits*], [*Field*], [*Meaning*]),
        [`7`], [Kind], [`0` = sound, `1` = group],
        [`6-0`], [Number], [The sound number or the group number],
    ),
    caption: [The encoding of a table entry],
)

An entry that names a group recalls that group. An entry that names a sound selects that sound. The number stays on
7 bits, so the table reaches the sound numbers `0` to `127` and the group numbers `0` to `127`; the instrument
recognises the sound numbers `0` to `97` and the group numbers `0` to `19`.

== The factory table

The factory table is the identity: byte `i` holds the value `i`, so the program `n` selects the sound `n`.

#kfigure(
    ptable(
        columns: (auto, auto, auto, auto),
        head([*Program*], [*Kind*], [*Number*], [*Selection*]),
        [`0`], [Sound], [`0`], [The user sound 0],
        [`1`], [Sound], [`1`], [The user sound 1],
        [`20`], [Sound], [`20`], [The first factory sound],
        [`97`], [Sound], [`97`], [The last factory sound],
    ),
    caption: [The first entries of the factory table],
)

To select a group, a table entry sets bit 7: the value `0x85` names the group `5`, and the value `0x20` names the
sound `32`.

== Writing the table

The table is read with a Program change table request, answered by a 128-byte dump; #cref(<chap-bulk-dump>) gives
the frame. The same mode carries the block in the other direction.

#caveat[
    The request returns the table; the handling of an incoming Program change table dump is not established. A host
    that programs a table reads it back to check the result.
]
