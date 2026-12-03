#import "../common/settings.typ": *
#import "lib.typ": *

#part("Banks, groups and settings")

#chapter("Groups", l: "chap-groups")

A group is the multitimbral setup of the instrument: its 82 bytes hold 9 fields for each of the 8 banks, then a
10-character name. A bank is 1 of the 8 MIDI parts, and a group stores, for every part, which sound it plays and how
it plays it. Every field is a block of 8 bytes, 1 per bank: byte `i` of a block sets bank `i`.

#figure(
    ptable(
        columns: (auto, auto, auto, auto, 1fr),
        head([*Dump offset*], [*Size*], [*Field*], [*`oo`*], [*Values*]),
        [`00` to `07`], [8], [Sound], [`0`], [The sound of the bank, `0-99`],
        [`08` to `0F`], [8], [MIDI channel], [`1`], [`0-16`, `0` = OMNI],
        [`10` to `17`], [8], [Volume], [`2`], [`0-99`],
        [`18` to `1F`], [8], [Pan], [`3`], [signed `-7` to `+7`, `0xF9` to `0x07`],
        [`20` to `27`], [8], [Modulation sources], [`4`], [6 bits, see below],
        [`28` to `2F`], [8], [Transpose], [`5`], [signed `-12` to `+12` semitones],
        [`30` to `37`], [8], [Detune], [`6`], [signed `-19` to `+19`],
        [`38` to `3F`], [8], [Split, low note], [`7`], [`24-102`],
        [`40` to `47`], [8], [Split, high note], [`8`], [`24-102`],
        [`48` to `51`], [10], [Name], [—], [ASCII `32-127`],
    ),
    caption: [The 82 bytes of a group],
)

The `oo` column gives the offset that a Parameter Change uses to reach 1 bank of the current group, as
#cref(<chap-parameter-change>) describes. The transposition and the detune follow the two's complement rule of the
sound parameters: `0x00` is 0, and a negative value counts down from `0xFF`.

The 2 split fields hold the low and the high note of the split, as MIDI note numbers from `24` to `102`.

== The modulation sources

The field at `0x20` selects, for 1 bank, which sources move the destination nodes of its sound. Each bit enables 1
source:

#kfigure(
    ptable(
        columns: (auto, auto),
        head([*Bit*], [*Source*]),
        [`0`], [Velocity],
        [`1`], [Controller],
        [`2`], [Modulation wheel],
        [`3`], [Aftertouch],
        [`4`], [Pitch bend],
        [`5`], [LFO],
    ),
    caption: [The 6 sources of a bank],
)

#cref(<chap-modulation>) describes the depths that a sound applies to these sources. The field decides whether the
bank uses them: a bank with bit 0 set applies the velocity depth of its sound.

== The current group and the stored group

The instrument plays 1 group, the *current group*, and stores 20 groups. The 2 hold the same 82 bytes and the same
layout:

- *A stored group* answers a One Group dump (mode `02`), for the group number from `0` to `19`.
- *The current group* answers a Current Group dump (mode `07`). It starts as a copy of a stored group and follows the
  edits made from the front panel or by a Parameter Change.
- A Parameter Change with a parameter number from `28` to `2F`, or `30` for the name, writes the current group. The
  stored group keeps its bytes.
- A Parameter Change with the parameter number `32` recalls a stored group into the current group; the value is the
  group number, from `0` to `19`.

A group is selected from the front panel, by a Remote Buttons frame, or through the program change table.

== The banks

The 8 banks are the 8 MIDI parts of the instrument, numbered `0` to `7`, and the byte `i` of a field belongs to bank
`i`. The MIDI channel is a field of its own, so the bank number and the channel are independent: 2 banks may share a
channel, and the 8 banks may use any channels of the instrument.
