#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The Yamaha TX-81z is a 4-operator FM sound generator of 1987. Its voices, its performances, its
system settings and its micro-tuning tables can be read and written over MIDI with *SysEx* messages.
This guide describes that protocol precisely enough to implement editors, librarians and backup
tools for the instrument.

#figure(
  image("assets/tx81z-front.png", width: 95%),
  caption: [The TX-81z],
)

== The data model

The instrument organises its data in 10 memory blocks:

#figure(
  ptable(
    columns: (auto, 1fr, auto, auto),
    head([*Memory block*], [*Content*], [*Bytes*], [*Per bulk*]),
    [*VCED*], [A voice in the exchange format shared with the DX21, the DX27 and the DX100], [93], [—],
    [*ACED*], [The TX-81z's additional voice parameters], [23], [—],
    [*VMEM*], [The voice's stored image], [128], [32 voices],
    [*PCED*], [A performance in the edit buffer], [110], [—],
    [*PMEM*], [The performance's stored image], [76], [32 performances],
    [*System*], [The master tuning, the MIDI switches and the 16 identity characters], [27], [—],
    [*Effect*], [The effect 1 and effect 2 settings and the chord table], [55], [—],
    [*Program change table*], [The memory assigned to each of the 128 program change numbers], [256], [—],
    [*Octave micro-tuning*], [A correction per key of 1 octave], [24], [—],
    [*Full-keyboard micro-tuning*], [A correction per key of the 88-note range], [256], [—],
  ),
  caption: [The 10 memory blocks],
)

The *chord table* of the effect block gives 4 notes to each key of the C3–B3 octave: 1 key then
sounds up to 4 notes, and the instrument plays the chord at once. A sequencer writes the chord note
by note, which leaves the table to a performance from the keyboard.

A voice and a performance have 2 destinations:

- The *edit buffer* holds the object the instrument works with. A write to the edit buffer changes
  the sound at once and is lost at power-off.
- A *memory* holds the stored objects. The instrument keeps 32 user voices, 128 ROM voices and 32
  performances.

The edit buffer is split in 2: the VCED and ACED buffers hold the voice, the PCED buffer holds the
performance. #cref(<chap-addressing>) gives each memory block's address and the memory layout.

== The 4-operator voice

A voice is built on 4 operators, numbered OP1 to OP4. Each operator has an envelope, a frequency
ratio or a fixed frequency, a waveform and a level. An algorithm connects the operators, and a
feedback loop surrounds an operator. The voice also holds 2 LFOs, a pitch envelope and the breath
controller, foot controller and modulation wheel settings.

The ACED block extends the DX21 family voice with 8 operator waveforms, the fixed frequency
mode and the EG shift. A voice exchanged with a DX21, a DX27 or a DX100 therefore travels in the VCED
format only; #cref(<chap-dx-compatibility>) gives the differences.

== Scope

This guide covers the instrument's protocol. 2 areas belong to other documents:

- *The sound engine*: this guide gives each parameter's name, range and position; the
  owner's manual describes how a parameter shapes the sound.
- *The front panel*: the owner's manual covers the menus, the display and the editing buttons.

This guide states the instrument's behaviour. It gives the parameter numbers and the block
offsets as they travel in the messages and in the stored images.

== Conventions

A *parameter number* is the value carried by `CMD_PARAM`. A *block offset* is a byte's position in a stored memory block; the 2 numbering schemes differ, and a table always names the
one it uses. In a parameter table, the address is written in decimal, as the manual and the
`CMD_PARAM` use it.

Hexadecimal message bytes are written bare: `F0 43 1C 12`. A hexadecimal value cited in a
sentence carries its prefix: `0x05`. A 14-bit size or value is carried on 2 bytes of 7 bits, high
bits first.
