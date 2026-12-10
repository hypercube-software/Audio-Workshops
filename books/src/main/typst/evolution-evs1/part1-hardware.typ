#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The EVS-1 is a rack unit of the early 1990s. Two integrated circuits carry the machine: an 8-bit microcontroller
that runs the operating system, and a music processor that calculates the notes. Around them sit the 2 ROMs and the
RAM.

The chapter describes them because they set the frame of the protocol: 16 voices, 28 algorithms, 98 sounds and 1
sample ROM.

#figure(
  image("assets/evs1-board.jpg", width: 92%),
  caption: [The EVS-1 board#footnote[Photo: #link("https://www.deepsonic.ch/deep/htm/evolution_evs-1.php")[deep!sonic].]],
)

The board carries the 2 ultraviolet EPROMs, IC4 for the OS and IC6 for the samples, the microcontroller and the
CS8905 with its own clock.

== The 2 chips

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Chip*], [*Role*], [*Resources*]),
        [Microcontroller], [Operating system: front panel, MIDI, SysEx, memory],
          [8051 core, 80C552 family, 64 KiB of external memory],
        [Music processor], [16 voices, synthesized and converted to stereo],
          [Crystal CS8905, 44.1 kHz, 16-bit output],
    ),
    caption: [The 2 chips that carry the EVS-1],
)

=== The microcontroller

- It is an *8051 core* in the *80C552* variant: 8 bits, 256 bytes of internal RAM, an analog-to-digital converter,
  2 serial ports and 3 timers.
- It addresses *64 KiB* of external memory, which holds the RAM and the MIDI buffers.
- It runs the operating system: front panel, MIDI reception, SysEx answers, and the factory data it loads at
  power-on.

=== The music processor

- It is a *Crystal Semiconductor CS8905*, sold as a *programmable music processor*: 16-note polyphony, 16 timbres
  and a 16-bit stereo output at 44.1 kHz.
- It carries 2 small internal memories: 256 × 15-bit words for the algorithms and 256 × 19-bit words for the 16 voices.
- It runs from a 45.1584 MHz clock, which gives the 44.1 kHz sample rate.
- It reads its samples from an external ROM, up to 64 Mi with paging; the EVS-1 fits 1 ROM of 64 KiB.

== The 2 ROMs

- The *OS ROM* (IC4) is 32 KiB: about 11 KiB of code, then the factory data: the 20 groups, the 98 sound names, the
  98 parameter blocks and the tables of the 28 algorithms.
- The *sample ROM* (IC6) is 64 KiB: the PCM waves, 1 page of 256 bytes per period of a waveform. Its header reads
  `Sample Rom Version 1.3 09/08/90`.

The EVS-1 of this guide runs OS v1.4, with the sample ROM of version 1.3.

== The firmware

The manufacturer's documentation covers the front panel and a MIDI implementation chart. The SysEx command set, the
block layouts and the checksum rules of this guide come from the OS ROM.

- The command set and the dump formats come from the code: the frames of this guide are the ones the OS accepts and
  emits.
- The checksum routine adds the logical bytes, which is why the checksum of #cref(<chap-encodings>) runs on the
  logical bytes.
- The 28 algorithms are micro-programs of 30 instructions of 15 bits, loaded into the music processor by the OS.
  Crystal leaves the instruction set out of its datasheet; the same part was sold by Dream as the *SAM8905*, whose
  programmer's manual gives the encoding. #cref(<chap-algorithms>) lists the 28 programs.

== What stays an interpretation

- The *scale* of a level and the amount of a feedback: the micro-program of an algorithm gives its structure, not the
  numbers behind each level.
- 2 modifiers of the micro-instruction set, *WXY* and *USP*, keep a reading that the manuals leave implicit.
