#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Addressing and memories", l: "chap-addressing")

The protocol has no general address space. Each block is named by its format byte or by its
10-character name, and the destination follows from the block.

== The edit buffer

The voice edit buffer holds the voice the instrument works with. A parameter change with the type 12
writes it; a parameter change with the type 13 writes its additional parameters. A VCED bulk replaces
it. The edit buffer is not stored in a memory by itself: the instrument copies it to a user voice when
it receives `STORE`, from the front button or from the remote switch.

== The user memory

The instrument keeps 100 user voices and 100 preset voices.

- Preset voices live in ROM. They are read-only.
- User voices live in the battery-backed RAM. A write replaces the stored voice.

A program change selects 1 of the 100 voices, from 0 to 99. The program change follows the selected
bank: preset, user or card.

== The 32-voice dump

The VMEM bulk reads and writes the user memory.

- A request returns the user voices 0 to 31, whatever bank and whatever voice are selected on the panel.
- A bulk written to the instrument replaces the same 32 user voices.

The dump is not a snapshot of the selected bank: the preset ROM is never the source of a VMEM dump.

The complete 100-voice memory is sent by the panel bulk, in 4 VMEM messages. Each message starts at a
different voice, so the 4 messages overlap.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*First voice*], [*Content*]),
    [1], [0], [Voices 0-31],
    [2], [25], [Voices 25-56],
    [3], [50], [Voices 50-81],
    [4], [75], [Voices 75-99 and 7 initial voices],
  ),
  caption: [The 4 messages of the panel bulk],
) <tab-panel-bulk>

Blocks 1 to 3 carry 32 real voices, and their last 7 voices overlap the next block. Block 4 is padded
to 32 with initial voices. Each block is preceded by the 7-byte message `F0 43 1n 24 07 0n F7`, where `n`
is the block number from 1 to 4. This is the only use of the switch remote with a parameter below 91.

A backup that needs all 100 voices reads the 4 messages and keeps each voice once.

== The memory protect

The memory protect `MLOCK` is the system setup byte 3.

- A VCED, ACED, ACED2, EFEDS or system bulk replaces its block even when `MLOCK` is 1.
- A VMEM bulk is ignored when `MLOCK` is 1.

#caveat[
  A 32-voice restore fails silently while the memory protect is on. The instrument answers no error
  message: a read-back is the only way to confirm the write.
]

== The performance

The system setup holds 1 performance of 8 instruments. Each instrument has its own block of 12 bytes:
maximum notes, memory type, voice number, receive channel, note limits, detune, note shift, volume,
output assignment, LFO select and 1 reserved byte.

In MULTI mode, the 8 instruments receive the channel messages on 8 channels. A parameter change stays on
the receive channel of the instrument, whatever the part.

== The destinations

#kfigure(
  ptable(
    columns: (auto, 1fr, 1fr),
    head([*Block*], [*Write to*], [*Read from*]),
    [VCED], [The voice edit buffer], [The voice edit buffer],
    [ACED], [The additional parameters of the edit buffer], [The same buffer],
    [ACED2], [The after touch parameters of the edit buffer], [The same buffer],
    [VMEM], [The 32 user voices], [The 32 user voices],
    [EFEDS], [The effect settings], [The effect settings],
    [System setup], [The system block and the performance], [The same block],
    [Song data], [The settings of the current song], [The same settings],
  ),
  caption: [The destination of each block],
) <tab-destinations>

A parameter change always writes the edit buffer, except the system parameters, which belong to the
system block and are written through its bulk.
