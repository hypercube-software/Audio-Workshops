#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Tuning and firmware", l: "chap-tuning-firmware")

Two families of messages sit outside the patch protocol: the MIDI Tuning Standard, which tunes the instrument, and the
firmware update container, which replaces its program. Each family has its own header and framing, separate from the
Summit patch header of #cref(<chap-frames>).

== MIDI Tuning Standard

The Summit implements the MIDI Tuning Standard (MTS). The standard defines 2 kinds of tuning messages: a single note
change, sent in real time, and a bulk dump, which carries a complete tuning table.

The universal messages use device ID `00`, the MIDI-wide broadcast value; the patch device byte selects the Summit in
the patch messages.

=== Single note tuning change

A real-time single note change has this message:

#nonum[
```
F0 7F 00 08 02 <program> <count> <note> <semitone> <fraction MSB> <fraction LSB> F7
```
]

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Field*], [*Size*], [*Meaning*]),
    [`program`], [1], [The tuning program, 0 to 127],
    [`count`], [1], [The number of note changes in the message; 1 for a single note],
    [`note`], [1], [The MIDI note number, 0 to 127],
    [`semitone`], [1], [The semitone within the octave],
    [`fraction MSB`], [1], [The high 7 bits of the fraction of a semitone],
    [`fraction LSB`], [1], [The low 7 bits of the fraction],
  ),
  caption: [The single note tuning change],
)

The 2 fraction bytes form a 14-bit value in units of 0.04 cent. The Summit uses the high 8 bits of the fraction; the
low 6 bits complete the 14-bit value defined by MTS. A tool that sends a tuning written for another instrument can keep
the full 14-bit value.

=== Bulk dump

A tuning table is read with a bulk dump request:

#nonum[
```
F0 7E 00 08 00 <table> F7
```
]

The answer is:

#nonum[
```
F0 7E 00 08 01 <table> <name 16 ASCII> [xx yy zz]×128 <checksum> F7
```
]

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Field*], [*Size*], [*Meaning*]),
    [`table`], [1], [The tuning table number],
    [`name`], [16], [ASCII name, padded with spaces],
    [`tuning`], [384], [128 notes of 3 bytes: note, semitone, fraction],
    [`checksum`], [1], [XOR of the data bytes, masked to 7 bits],
  ),
  caption: [The tuning bulk dump answer],
)

The answer is 408 bytes long. Its checksum follows the MTS standard; the Summit patch messages use their own framing. A
tool that checks the tuning dump applies the MTS rule.

== The firmware update container

The Summit update file is a SysEx file with its own header. It is a sequence of positional blocks: the receiver
derives each block's address from its position in the image, so the container itself is a positional stream.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Message*], [*Content*]),
    [`F0 00 20 29 00 71 <8 bytes> F7`], [Header, sent once at the start],
    [`F0 00 20 29 00 72 <37 septets> F7`], [A block of 32 bytes, starting at image offset `0x20`],
    [`F0 00 20 29 00 73 <37 septets> F7`], [The vectors `0x00` to `0x1F`, sent last],
  ),
  caption: [The 3 messages of the update container],
)

The 37 septets form a big-endian stream of 256 bits, followed by 3 padding bits set to zero. The 256 bits are the 32
bytes of the block.

The header message carries the product and the version:

#nonum[
```
F0 00 20 29 00 71 01 33 00 00 02 01 02 06 F7
```
]

The first 2 data bytes are the product `01 33`, least significant byte first, which is the product ID `0x0133` already
seen in the identity answer. The next 4 bytes are the version digits `2`, `1`, `2` and `6`, one decimal digit per byte.
The 2 bytes between the product and the version are zero.

The image of firmware 2.2 build 2121 loads at address `0x0800C000` and is 278,976 bytes long. The commands `71`, `72`
and `73` belong to the update container, with their own framing.

The FPGA uses the command `0x7C`; this guide leaves its payload out of scope.

== The bootloader

The update is received in a bootloader mode. To enter it, hold the 3 buttons at the left of the main display while
powering the unit on. The USB MIDI port then appears under the name *Summit Bootloader*. In normal mode, the same port
appears under the name *Summit*.

The bootloader mode accepts the update container. A patch editor connected to the normal port sees the patch protocol
of #cref(<chap-frames>); the update messages belong to the bootloader side.
