#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The Yamaha TX-81z is a 4-operator FM sound generator of 1987. Its voices, its performances, its
system settings and its micro-tuning tables can be read and written over MIDI with *SysEx* messages.
This guide describes that protocol precisely enough to implement editors, librarians and backup
tools for the instrument.

The TX-81z belongs to the Yamaha instruments that carry no model ID in their frames. The low nibble
of the third byte designates the basic channel, and the message class is given by the high nibble.
#cref(<chap-frames>) describes that framing.

== The data model

The instrument organises its data in 10 blocks:

- A *VCED* block is 1 voice in the exchange format shared with the DX21, the DX27 and the DX100. It
  occupies 93 bytes.
- An *ACED* block holds the additional voice parameters of the TX-81z. It occupies 23 bytes.
- A *VMEM* block is the stored image of a voice. It occupies 128 bytes, and 1 bulk carries 32 voices.
- A *PCED* block is 1 performance in the edit buffer. It occupies 110 bytes.
- A *PMEM* block is the stored image of a performance. It occupies 76 bytes, and 1 bulk carries 32
  performances.
- The *system* block holds the master tuning, the MIDI switches and the 16 identity characters. It
  occupies 27 bytes.
- The *effect* block holds the effect 1 and effect 2 settings and the chord table. It occupies 55
  bytes.
- The *program change table* assigns 1 memory to each of the 128 program change numbers. It occupies
  256 bytes.
- The *octave micro-tuning* table holds 1 correction per key of 1 octave. It occupies 24 bytes.
- The *full-keyboard micro-tuning* table holds 1 correction per key of the 88-note range. It
  occupies 256 bytes.

A voice and a performance have 2 destinations:

- The *edit buffer* holds the object the instrument works with. A write to the edit buffer changes
  the sound at once and is lost at power-off.
- A *memory* holds the stored objects. The instrument keeps 32 user voices, 128 ROM voices and 32
  performances.

The edit buffer is split in 2: the VCED and ACED buffers hold the voice, the PCED buffer holds the
performance. #cref(<chap-addressing>) gives the address of each block and the layout of the
memories.

== The 4-operator voice

A voice is built on 4 operators, numbered OP1 to OP4. Each operator has an envelope, a frequency
ratio or a fixed frequency, a waveform and a level. An algorithm connects the operators, and a
feedback loop surrounds 1 operator. The voice also holds 2 LFOs, a pitch envelope and the modulation
settings of the breath controller, the foot controller and the modulation wheel.

The ACED block extends the voice of the DX21 family with 8 operator waveforms, the fixed frequency
mode and the EG shift. A voice exchanged with a DX21, a DX27 or a DX100 therefore travels in the VCED
format only; #cref(<chap-dx-compatibility>) gives the differences.

== Scope

This guide covers the protocol of the instrument. 2 areas belong to other documents:

- *The sound engine*: this guide gives the name, the range and the position of each parameter; the
  owner's manual describes how a parameter shapes the sound.
- *The front panel*: the owner's manual covers the menus, the display and the editing keys.

This guide states the behaviour of the instrument. It gives the parameter numbers and the block
offsets as they travel in the messages and in the stored images.

== Conventions

A *parameter number* is the value carried by the parameter change message. A *block offset* is the
position of a byte in a stored block; the 2 numbering schemes differ, and a table always names the
one it uses. In a parameter table, the address is written in decimal, as the manual and the
parameter change message use it.

Hexadecimal bytes of a message are written bare: `F0 43 1C 12`. A hexadecimal value cited in a
sentence carries its prefix: `0x05`. A 14-bit size or value is carried on 2 bytes of 7 bits, high
bits first.
