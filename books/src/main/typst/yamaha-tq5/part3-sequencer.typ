#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Sequencer", l: "chap-sequencer")

The TQ-5 has an 8-track sequencer at a resolution of 1/39 of a note. Its sequence travels in the NSEQ
container, and its settings travel in a separate song data block.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Item*], [*Value*]),
    [Tracks], [8],
    [Resolution], [1/39 of a note, internal clock],
    [Capacity], [10000 notes, 999 measures],
    [Tempo], [60-180 BPM, internal or MIDI clock],
    [Songs], [1 in the internal memory],
  ),
  caption: [The sequencer],
) <tab-sequencer>

== The NSEQ message

The sequence is a universal block, but its data is written in ASCII hexadecimal: each binary byte takes 2
characters 0 to 9 and A to F, most significant digit first.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, 0x210),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[0A],
      bytes(2, fill: l_green)[04 0A],
      bytes(10, fill: l_red)[LM  NSEQ],
      bytes(48, fill: l_yellow)[… 512 ASCII …],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(14)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [sequence group]),
    (l_green, [byte count 522, name included]),
    (l_red, [sequence name]),
    (l_yellow, [256 binary bytes as 512 characters]),
    (l_purple, [checksum, name included]),
  ),
  caption: [The NSEQ message],
) <fig-nseq>

The byte count `04 0A` is 522: the 10 name characters and the 512 ASCII characters of 1 packet. It does
not count the repeated header or the total length of the sequence.

== The packets

A packet carries 256 binary bytes as 512 ASCII characters and 1 checksum. When the sequence exceeds 256
bytes, the instrument sends 1 single SysEx message that chains several packets.

Each packet repeats the 12-byte header `04 0A LM  NSEQ`. The repeated header is outside the checksum:
each checksum covers the 10 name characters and the 512 characters of its own packet.

A 2-packet sequence of 512 binary bytes gives a message of 1055 bytes. A 3-packet sequence with after touch
gives 1580 bytes, with its own checksums.

== The decoded stream

The ASCII characters decode to a byte stream. It is not a MIDI stream:

- The 8 bits of each byte come from the 2 hexadecimal characters, so bit 7 carries data here.
- A byte whose bit 7 is 1 opens an event.
- The bytes whose bit 7 is 0 carry its values.
- Each track starts with `F0` and its number, and ends with `F2`; an empty track is omitted.

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Byte*], [*Meaning*]),
    [`0ttttttt`], [Short duration, in 39ths of a note],
    [`0ttttttt 0ttttttt`], [Long duration, high bits then low bits],
    [`1c0ddddd 0kkkkkkk 0vvvvvvv`], [Short note: duration, note, velocity],
    [`1ddddddd 0ddddddd 0kkkkkkk 0vvvvvvv`], [Long note, velocity above 40],
    [`1ddddddd 0ddddddd 0ttttttt 0kkkkkkk`], [Long note, velocity 40],
    [`11111010 nnnnnnn vvvvvvv`], [Poly after touch],
    [`11111011 ccccccc vvvvvvv`], [Control change],
    [`11111100 ppppppp`], [Program change],
    [`11111101 vvvvvvv`], [Channel after touch],
    [`11111110 lllllll mmmmmmm`], [Pitch bend, low bits then high bits],
    [`11110101 xx`], [Control or time event, 2 bytes],
  ),
  caption: [The events of a track],
) <tab-events>

The letters of the patterns name their fields:

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Letter*], [*Field*]),
    [`t`], [Duration, in 39ths of a note],
    [`d`], [Duration of a note event, in 39ths of a note],
    [`k`], [Note],
    [`v`], [Velocity, or the value of a control change],
    [`n`], [Note of a poly after touch],
    [`c`], [Controller number],
    [`p`], [Program number],
    [`l`], [Pitch bend, low bits],
    [`m`], [Pitch bend, high bits],
    [`x`], [The 2 bytes of the event],
  ),
  caption: [The letters of the events],
) <tab-event-letters>

The note and the velocity are MIDI values.

For instance, a short note of duration 5, on the note C4 (60) and at velocity 100, travels as the 6
characters `853C64` in the NSEQ message:

#figure(
  frame(
    bytefield(
      bpr: 192,
      byte-ruler(24),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[0A]],
      bytes(2, fill: l_green)[04 0A],
      bytes(10, fill: l_red)[LM  NSEQ],
      bytes(1, fill: l_yellow)[8],
      bytes(1, fill: l_yellow)[5],
      bytes(1, fill: l_yellow)[3],
      bytes(1, fill: l_yellow)[C],
      bytes(1, fill: l_yellow)[6],
      bytes(1, fill: l_yellow)[4],
      bytes(1, fill: l_purple)[#vlabel[sum]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [sequence group]),
    (l_green, [byte count 522, name included]),
    (l_red, [sequence name]),
    (l_yellow, [the note as ASCII hexadecimal]),
    (l_purple, [checksum, name included]),
  ),
  caption: [1 note in the NSEQ message],
)

The 6 characters decode to the 3 bytes `85 3C 64`, which form 1 short note:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*ASCII*], [*Byte*], [*Field*]),
    [`8 5`], [`85`], [`1c0ddddd`: duration 5],
    [`3 C`], [`3C`], [`0kkkkkkk`: note 60, C4],
    [`6 4`], [`64`], [`0vvvvvvv`: velocity 100],
  ),
  caption: [The decoded note],
)

The rest of the track is filled with `F8`.

== The song data

The settings of the song form a universal block of 38 bytes, named `LM  8036SQ`. Its byte count
`00 30` covers the 10 name characters and the 38 bytes, for a message of 56 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 30],
      bytes(10, fill: l_red)[LM  8036SQ],
      bytes(38, fill: l_yellow)[38 bytes],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(8)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 48, name included]),
    (l_red, [song data name]),
    (l_yellow, [the 38 song bytes]),
    (l_purple, [checksum, name included]),
  ),
  caption: [The song data bulk],
) <fig-song>

A request with the name `LM  8036SQ` returns the block. The instrument answers it in sequencer mode
only.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Content*]),
    [`0`], [1], [Maximum notes of track 1, 0-7],
    [`1`], [1], [Voice bank of track 1],
    [`2`], [1], [Voice number of track 1, 0-99],
    [`3-23`], [21], [Tracks 2 to 8, 3 bytes each],
    [`24`], [1], [Effect number, 1-10],
    [`25`], [1], [Effect time],
    [`26`], [1], [Effect balance],
    [`27-34`], [8], [Song name, ASCII],
    [`35`], [1], [Tempo, 50-180],
    [`36`], [1], [Time signature code],
    [`37`], [1], [Reserved],
  ),
  caption: [The 38 bytes of song data],
) <tab-song>

The time signature is a code from 0 to 11: 0 is 1/4, 1 is 2/4, 2 is 3/4, 10 is 7/8 and 11 is 9/8. The
codes 3 to 9 are not documented.

== The sequencer mode

A remote switch and a SysEx write are ignored while the sequencer mode is active: the instrument suspends
the MIDI input, and only the physical buttons control REC, START and STOP. The transport messages of the
sequencer are the MIDI clock and Start/Continue/Stop.

#caveat[
  The sequencer cannot be driven over SysEx: a tool backs up the sequence and the song data, and leaves
  the recording, the start and the stop to the front panel.
]
