#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The Yamaha TQ-5 is a 4-operator FM sound generator of 1988, in a desktop case without keyboard. It
belongs to the YS200, YS100 and B200 family: the 4 instruments share the FM engine and a large part of
the protocol. The TQ-5 adds an 8-track sequencer.

Its voices, its system setup, its effect settings and its songs can be read and written over MIDI with
*SysEx* messages. This guide describes that protocol precisely enough to implement editors,
librarians and backup tools for the instrument.

#figure(
  image("assets/tq5-front.jpg", width: 88%),
  caption: [The TQ-5],
)

== The data model

The instrument organises its data in 7 blocks and 1 sequence container:

- A *VCED* block is 1 voice in the exchange format of the family. It occupies 93 bytes.
- A *VMEM* block is the stored form of 32 voices. It occupies 4096 bytes, 128 bytes per voice.
- An *ACED* block holds the additional voice parameters of the family. It occupies 23 bytes.
- An *ACED2* block holds the after touch settings of a voice. It occupies 10 bytes.
- The *EFEDS* block holds the effect preset, its time and its balance. It occupies 3 bytes.
- The *system setup* holds the master tuning, the MIDI channels, the memory protect and the 8
  instruments of the performance. It occupies 100 bytes.
- The *song data* holds the 8 track settings and the name of a song. It occupies 38 bytes.
- The *NSEQ* container carries the binary stream of the 8-track sequencer, in ASCII hexadecimal.

The 5 voice blocks travel as universal bulks with a 10-character name; the VCED and VMEM travel in
their own formats. Part I, chapter 5 gives the destination of each block.

== The edit buffer and the memories

A voice has 2 destinations:

- The *edit buffer* holds the voice the instrument works with. A write to the edit buffer changes the
  sound at once and is lost at power-off.
- The *user memory* holds 100 voices. A write to a memory replaces the stored voice.

The VCED, ACED and ACED2 blocks describe 1 voice together. A parameter change writes the edit buffer.
A VMEM bulk reads or writes 32 user voices; the panel bulk sends 4 VMEM messages that cover the 100
voices.

The 100 preset voices live in ROM and are read-only. The 100 user voices and the song memory are backed
by a battery.

== The 4-operator voice

A voice is built on 4 operators, numbered OP1 to OP4. Each operator has an envelope, a frequency ratio
or a fixed frequency, a waveform and a level. An algorithm connects the operators, and a feedback loop
surrounds 1 operator. The voice also holds 2 LFOs, a pitch envelope and the modulation settings of the
breath controller, the foot controller, the modulation wheel and the after touch.

The ACED and ACED2 blocks extend the voice of the family with 8 operator waveforms, the fixed
frequency mode, the EG shift, the reverb rate and the after touch settings.

== The sequencer

The 8-track sequencer records note, velocity, after touch, control change, program change and pitch
bend events, at a resolution of 1/39 of a note. The song data block holds the voice of each track, the
effect settings, the name, the tempo and the time signature.

The NSEQ container carries the sequence itself. The data is written in ASCII hexadecimal and split in
packets of 256 binary bytes. Part III, chapter 3 describes the framing and the decoded stream.

== Scope

This guide covers the protocol of the instrument. 2 areas belong to other documents:

- The sound engine: this guide gives the name, the range and the position of each parameter; the
  owner's manual describes how a parameter shapes the sound.
- The front panel: the owner's manual covers the menus, the display and the editing buttons.

This guide states the behaviour of the instrument. It gives the type code, the parameter number and the
block offset as they travel in the messages.

== Conventions

A *parameter number* is the value carried by a parameter change. A *block offset* is the position of a
byte in a stored block. The 2 numbering schemes differ, and a table always names the one it uses.

The message bytes are hexadecimal. The ranges and the parameter numbers of the tables are decimal, as the
message uses them. A 14-bit byte count is carried on 2 bytes of 7 bits, high bits first.

The examples use channel 1, i.e. `n = 0`, unless stated otherwise.
