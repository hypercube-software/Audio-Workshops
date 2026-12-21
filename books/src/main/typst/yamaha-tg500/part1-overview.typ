#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The Yamaha TG-500 is a digital sound generator of 1992, built on *AWM2* sample playback. Its voices,
its drum kit, its performances, its multis and its setup can be read and written over MIDI with
*SysEx* messages. This guide describes that protocol precisely enough to implement editors,
librarians and backup tools for the instrument.

#figure(
  image("assets/tg500.jpg", width: 92%),
  caption: [The TG-500#footnote[Photo: #link("https://www.deepsonic.ch/deep/htm/yamaha_tg500.php")[Deepsonic].]],
)

== The 2 generation units

The TG-500 is organised around 2 independent AWM2 generation units, labelled *A* and *B*, of 32
notes each.

- A *waveform* belongs to unit A or to unit B. The wave number determines the unit; no separate voice
  parameter selects it.
- A *voice* uses 1 waveform. The owner's manual calls it the *normal voice*. It is produced by a
  single unit and is capped at 32 notes.
- A *performance* stacks up to 4 voices. The polyphony reaches 64 notes when the layers use waveforms
  from both units, and stays at 32 notes when they use a single unit.
- A *multi* assigns 1 voice or 1 performance to each of its 16 instruments. The same split between
  the units applies.

== The data model

The instrument holds 4 kinds of playable objects:

- A *voice* is 1 sound. It uses 1 waveform, 1 filter, 3 envelopes and 1 LFO. Its bulk block
  `0065VC` occupies 206 bytes.
- A *drum voice* is a key map of 49 keys. Each key holds 1 waveform and its parameters. Its bulk block
  `0065DR` occupies 675 bytes.
- A *performance* stacks 4 voices. It holds the volume, the detune, the pan, the note and velocity
  limits and the offsets applied to the envelope, the filter and the LFO. Its bulk block `0065PF`
  occupies 256 bytes.
- A *multi* assigns a voice or a performance to 16 instruments. Its bulk block `0065MU` occupies 254
  bytes.

Two further blocks describe the instrument:

- The *setup* holds the master tuning, the MIDI switches and the program change table. Its bulk
  block `0066SY` occupies 288 bytes: 32 bytes of setup and 256 bytes of table.
- A *sample* can be transferred in the SY99 format (`0040SA`) or with CMD_SDS.

== The edit buffers

A voice and a drum voice have separate edit buffers:

- The *voice edit buffer* holds the voice being edited. A read uses the memory type `7F` and
  the number `00`.
- The *drum edit buffer* holds the drum kit being edited. A read uses the memory type `7F` and the
  number `3F`.

The 2 buffers coexist: selecting the drum does not erase the voice, and the reverse is also
true. A backup of the edited state reads both.

The *performance edit buffer* and the *multi edit buffer* follow the same scheme. The multi is
auto-stored when the play mode is left, which #cref(<chap-addressing>) describes.

== Scope

This guide covers the protocol of the instrument. 2 areas belong to other documents:

- *The sound engine*: this guide gives the name, the range and the position of each parameter; the
  owner's manual describes how a parameter shapes the sound.
- *The front panel*: the owner's manual covers the menus, the display and the play modes.

This guide states the behaviour of the instrument. It gives the parameter numbers and the block
offsets as they travel in the messages and in the stored blocks.

== Parameters and bulks

The settings of the instrument travel on 2 paths:

- *CMD_PARAM* addresses 1 parameter. The message carries its address and a 14-bit value, and a write
  changes that parameter alone.
- *CMD_BULK* transfers a complete section of the memory. 1 message carries every byte of a block, and
  the answer to CMD_REQUEST returns the same block. It is the only command that reaches every
  parameter of the instrument.

Almost every parameter has a CMD_PARAM address, whereas a few exist in the block only. The tables of
this guide give the address in the *Param* column and mark a parameter without one `N/A`.

== Conventions

A *bulk offset* is the position of a byte in the data block, from 0 to `L − 1`. A *parameter
address* is the 14-bit value carried by CMD_PARAM, written `p` in the tables. The 2
numbering schemes differ, and a table always names the one it uses.

The message bytes are hexadecimal. The ranges and the parameter numbers of the tables are decimal, as
the manual and the message use them. A 14-bit parameter address or value is carried on 2 bytes of 7 bits,
high bits first: parameter 139 is written `01 0B` (139 = 1 × 128 + 11), not `00 8B`, because `8B` is
not a valid 7-bit MIDI data byte.

A field marked *Off/On* is a byte or a bit, with 1 clear value and 1 set value. A field marked *—* is
reserved.
