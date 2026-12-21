#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The Yamaha CS1x is a 61-key sample-based synthesizer of 1996, built around the AWM2 tone generator
and aimed at dance and techno performance. It holds Preset and User Performances, 16-part Multi
Play with an early XG implementation, and a GS mode (named TG300B in the Yamaha documentation). This guide describes the SysEx protocol of
the instrument precisely enough to implement editors, librarians and backup tools.

#figure(
  image("assets/cs1x-front.jpg", width: 100%),
  caption: [The Yamaha CS1x#footnote[Photo:
    #link("https://fr.audiofanzine.com/synthe-numerique/yamaha/CS1X/")[Audiofanzine].]],
)

== The data model

The CS1x organises its data in 4 kinds of objects:

- A *Performance* is 1 sound made of up to 4 *Layers*, with common settings, effects and controller
  assignments. The instrument holds 128 Preset Performances in read-only ROM and 128 User
  Performances in read/write battery-backed SRAM.
- The *current Performance* is the working Performance. It is the edit buffer in volatile RAM: it is
  edited in place and lost at power-off.
- A *User Performance* is a stored Performance, at 1 of 128 locations in battery-backed SRAM.
- A *Layer* is 1 of the 4 voices of a Performance. It carries a bank and program number, a volume, a
  pan, a filter, envelopes, an LFO and effect sends.

A Performance uses 1 MIDI channel and up to 4 Layers, whereas Multi Play uses 16 Parts on 16 MIDI
channels. In Performance mode, Parts 5 to 16 of the Multi remain available to an external
sequencer; Parts 1 to 4 belong to the Layers of the Performance.

== Performances and voices

The CS1x has no Voice mode. The instrument selects a Performance, not a voice on its own: the voices
of the PRE banks belong to a Performance Layer. Playing 1 of them alone requires a Performance with
1 active Layer, so the user edits and stores 1 Performance for each voice.

The Bank Select and Program Change messages received in Performance mode select a Preset or User
Performance. The Preset Performances are factory data in ROM; the User Performances are stored in
battery-backed SRAM. Selecting either bank loads the Performance into the current Performance edit
buffer in RAM. A Layer chooses its voice with 3 fields of its own structure: *Voice Bank Number
MSB*, *Voice Bank Number LSB* and *Voice Number*. The Voice catalogs part lists the values of the
Performance and Layer fields.

== The protocol families

The CS1x uses 3 protocol families:

- The *CS1x native protocol* uses Yamaha manufacturer ID `43` and model ID `4B`. It addresses the
  CS1x System, the current Performance and the 128 User Performances with 3-byte addresses.
- The *XG protocol* uses Yamaha manufacturer ID `43` and model ID `4C`. It addresses the XG System,
  the 3 effect units, the 16 Multi Parts and the 2 Drum Setups.
- The *GS mode* (called TG300B in the Yamaha documentation) is Yamaha's compatibility mode for
  *Roland GS*, the competing tone-generator format. It provides 16 parts with 579 normal voices
  and 10 drum voices and is entered with the Roland GS Reset message.

The native model ID `4B` is the same model ID that the Yamaha QS-300 uses; the memory map of the
CS1x is its own.

== Scope

This guide covers the protocol of the instrument. 3 areas belong to other documents:

- *The sound engine*: this guide gives the name, the range and the position of each parameter; the
  owner's manual describes how a parameter affects the sound.
- *The front panel*: the owner's manual covers the menus, the display and the performance controls.
- *The MIDI implementation*: this guide covers the SysEx messages; the MIDI Implementation Chart
  covers the channel messages and their filters.

The XG part of this guide documents the early XG implementation of the CS1x. Later additions to the
XG format are outside the subset implemented by this instrument.

== Conventions

A byte is always written as 2 hexadecimal digits and set in a code font: `F0`, `7F`, `0A`. A field
that spans several bytes keeps its spaces in a message and in a table: `00 04 00 00`.

An *address* is written as 3 bytes, from high to low, as it travels in the message. A parameter
table gives the offset of a field from the start of its block. The prose writes an address as 1
hexadecimal number, `0x500000`, whereas the tables and the messages show the bytes `50 00 00`.

A *value* is written in decimal when it is the number shown by the instrument or sent by a
controller, and in hexadecimal when it is the encoded byte. A value that has a meaning is described
by that meaning, for instance `64` for the centre of a bipolar parameter.

This guide names each command after the operation it performs; the tables of the MIDI Protocol and
XG Protocol chapters are the references of those names. A command code itself appears only in the
tables that list the codes.
