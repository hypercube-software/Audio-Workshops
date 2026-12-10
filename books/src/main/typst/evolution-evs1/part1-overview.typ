#import "../common/settings.typ": *
#import "lib.typ": *

#part("The EVS-1 protocol")

#chapter("Overview", l: "chap-overview")

== Why this document?

The Evolution EVS-1 is a 16-voice, 8-part multitimbral expander of the early 1990s. It stores 98 sounds, 20
multitimbral setups that it calls *groups*, and 1 block of global settings, all of which can be read and written over
MIDI with *SysEx* messages. The goal of this guide is to describe that protocol precisely enough to let people
implement editors, librarians and backup tools for the instrument.

#figure(
  image("assets/evs1-front.jpg", width: 92%),
  caption: [The EVS-1#footnote[Photo: #link("https://www.deepsonic.ch/deep/htm/evolution_evs-1.php")[deep!sonic].]],
)

The manufacturer's MIDI implementation chart gives the frame layout, the command letters and the names of the
blocks. This guide uses the same frame and adds the offsets of every field, the range of every value and the
behaviour of each command on the instrument.

#caveat[
    *The word bank means a MIDI part here.* On most instruments, a bank is a set of presets. The EVS-1 keeps its 98
    sounds in 1 flat list, so it holds no bank of presets: its 8 *banks* are the 8 parts it plays at once, each with
    1 sound, 1 MIDI channel, 1 volume, 1 pan and its own part settings. The manufacturer uses the word in that
    sense, and this guide keeps it.
]

== Disclaimer

This document is *not* an official Evolution documentation. *Evolution* and *EVS-1* are trademarks of their
respective owners.

Parts of this document were generated with the help of AI agents. Although the author has reviewed and tested the
information, it may contain errors, omissions or misinterpretations, including in field offsets, sizes, value ranges
or checksum rules.

*Use this information at your own risk.* Sending incorrect or malformed data to a synthesizer through SysEx can
overwrite your patches, put the unit in an unexpected state, or in the worst case damage the hardware. The author
accepts no responsibility for data loss, malfunction or damage to any device resulting from the use of the information
contained in this document. Always back up your data before sending anything to your instrument, and test on a
non-essential sound first.

== The instrument model

The instrument organises its data in 5 objects:

- A *sound* is a patch: a 10-character name and 128 parameter bytes, 138 bytes in total. The sound memory is 1 list
  of 98 numbers: the 20 *user sounds* are writable, the 78 *factory sounds* are in ROM, and 2 further numbers select
  the PCM drum kits. A sound plays the role of a preset.
- A *bank* is a MIDI part: 1 of the 8 parts the instrument plays, with 1 sound, its own MIDI channel, 1 volume,
  1 pan, its modulation sources, its transpose, its detune and its note range.
- A *group* is the multitimbral setup of the 8 banks: for every bank, its sound, channel, volume, pan, modulation
  sources, transpose, detune and 2 split points, plus a 10-character name. The instrument keeps 20 groups, so a group
  plays the role of a multi or a performance.
- The *utility* block holds the 7 global settings: the controller number, the device ID, the memory protection,
  the MIDI filter, the master tune, the pitch bend range and the key mode.
- The *program change table* maps the 128 MIDI program numbers to a sound or a group. The instrument has no bank
  select, so the table is the only way to reach a group from a program change.

2 more objects carry no setting:

- The *LED state* describes what the front panel display shows. It is read from the unit, never written to it.
- The *current group* is the group the instrument plays. It starts as a copy of a stored group and follows the edits
  made from the front panel or from a Parameter Change.

== Sounds, banks and groups

The 3 numbering spaces are independent, and the same number does not name the same object in each of them:

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Object*], [*Numbers*], [*Meaning*]),
        [Sound], [`0` to `19`], [The 20 user sounds, the only writable ones],
        [Sound], [`20` to `97`], [The 78 factory sounds, read-only],
        [Sound], [`98`, `99`], [The 2 PCM drum kits, which carry no sound data],
        [Group], [`0` to `19`], [The 20 multitimbral setups, each one a set of the 8 banks],
        [Bank], [`0` to `7`], [The 8 MIDI parts of a group],
    ),
    caption: [The numbering spaces of the EVS-1],
)

A group picks 1 sound for each of its 8 banks, with the settings of that bank; the 98 sounds stay a single list shared
by the 20 groups.

A request for the sound `98` or `99` stays unanswered, as does a request for a group above `19`. The useful sound
range of the protocol is `0` to `97`.

== The 28 algorithms

A sound selects 1 of 28 fixed algorithms. Each algorithm is a program of 30 micro-instructions of 15 bits that the
instrument loads into the music processor before it plays the notes: the program changes, the circuits do not. The
algorithm field of a sound is 1 byte, at parameter offset `0x6A`; #cref(<chap-nodes>) gives it with the transposition
and the node parameters.

The official software editor displays the field plus 1: the value `2` appears as *3 FM3* on its screen. The names
are abbreviations: *FM* is frequency modulation, *PM* phase modulation, *PMFM* the 2 combined, *FB* feedback, and
*VOSIM* voice simulation; the editor spells out all 28. The diagrams of #cref(<chap-algorithms>) reproduce the ones of
the owner's manual: a circle is an oscillator, a triangle an amplifier, and a line carries the signal from 1 node to
the next; a line that climbs back to an earlier node is a feedback.

== Conventions

A byte is always written as 2 hexadecimal digits and set in a code font: `F0`, `7F`, `12`. A field that spans
several bytes keeps its spaces in a frame and in a table: `02 14`.

This guide distinguishes 2 offsets:

- A *parameter offset* is the `oo` byte of a Parameter Change: a number from `0x00` to `0x7F` that names 1 of the
  128 parameter bytes of a sound. The tables of Part II give it in the `oo` column.
- A *dump offset* is relative to the start of the block carried by a Bulk Dump. The sound dump begins with the 10
  name bytes, so its parameter bytes start at dump offset `0x0A`.

The 2 offsets differ by the 10 name bytes: dump offset = parameter offset + `0x0A`. #cref(<chap-sound-layout>) sets
the rule once for the sound block; the other blocks of this guide use the dump offset alone.

A *value* is written in decimal when the instrument shows it as a number, and in hexadecimal when it is the encoded
byte. A signed field is given with its sign and stored in two's complement, which the field tables say where it
applies.

A *frame offset* is relative to `F0`. The byte at offset `0x05` carries the command type and the device ID;
#cref(<chap-frames>) describes that byte.
