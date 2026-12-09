#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The M-Audio Venom is a virtual-analog synthesizer. Its patches, its multitimbral setups, its
arpeggiator patterns and its global settings can be read and written over MIDI with *SysEx*
messages. This guide describes that protocol precisely enough to implement editors, librarians and
backup tools for the instrument.

#figure(
  image("assets/venom-front.jpg", width: 100%),
  caption: [The Venom#footnote[Photo: #link("https://www.m-audio.com/legacy/venom.html")[M-Audio].]],
)

The protocol belongs to firmware *1.15.4-3904*. The message format and the parameter maps of this
book describe that firmware. A later firmware can add a parameter or change a range; the tables give
the ranges observed on this version.

== The data model

The Venom organises its data in 6 kinds of objects:

- A *Single patch* is 1 sound. It occupies 199 bytes and is stored in 4 banks of 128 patches.
- A *Multi* is a multitimbral setup of 4 parts. It occupies 173 bytes and is stored in 2 banks of
  128 multis.
- An *Arp header* describes the arpeggiator of 1 sound. It occupies 20 bytes and is stored in 2 banks
  of 128 Arp data objects.
- An *Arp pattern* is a sequence of note, controller and pitch-bend events. It occupies 1024 bytes
  and is stored in 2 banks of 128 patterns.
- The *global settings* are 1 block of 20 bytes.
- The *effects block* is a block of 30 bytes that holds the reverb, the delay, the mixer and the
  master EQ of the current sound.

A Single patch, a Multi, an Arp header and an Arp pattern have 2 destinations:

- The *edit buffer* holds the object the instrument works with. A write to the edit buffer changes
  the sound at once and is lost at power-off.
- A *bank* holds the stored objects. A write to a bank replaces the object at its bank and program
  number.

The edit buffer is divided into 18 selectors, 1 for the global block, 1 for the Single, 1 for the
Multi, 4 for the parts of the Multi, 1 for the effects block, 5 for the Arp headers and 5 for the Arp
patterns. #cref(<chap-addressing>) gives the selector of each block.

The Venom holds 512 Single patches in 4 banks, 256 Multis in 2 banks, 256 Arp headers and 256 Arp
patterns in 2 banks each. A Multi names 1 Single patch per part; the Single patch holds the synthesis
parameters, and the Multi holds the part mapping together with the settings of the part.
#cref(<chap-multi-parts>) describes that split.

== Scope

This guide covers the protocol of the instrument. 3 areas belong to other documents:

- *The sound engine*: this guide gives the name, the range and the position of each parameter; the
  owner's manual describes how a parameter affects the sound.
- *The front panel*: the owner's manual covers the menus, the display and the performance controls.
- *The MIDI implementation*: this guide covers the SysEx messages; the MIDI implementation chart covers
  the channel messages.

== Conventions

A byte is always written as 2 hexadecimal digits and set in a code font: `F0`, `7F`, `12`. A field
that spans several bytes keeps its spaces in a message and in a table: `7F 40`.

A *parameter offset* is the 14-bit value that a parameter message carries in its 2 address bytes. The
tables show it as the 2 bytes of the message, for instance `01 34`. The prose writes the same value
as 1 hexadecimal number, `0x0134`. #cref(<chap-encodings>) gives the encoding.

A *dump index* is the position of a byte in the unpacked block. It is a decimal number, from `0` to
the size of the block minus 1. A dump index drives the decoding of a block; a parameter offset drives
an individual read or write. The 2 numbers are independent, and the parameter tables give both.

A *value* is written in decimal when it is the number shown by the instrument or sent by a
controller, and in hexadecimal when it is the encoded byte. A value that has a meaning is described
by that meaning, for instance `64` for the centre of a bipolar parameter.

This guide names each command after the operation it performs; the table of #cref(<chap-frames>) is
the reference of those names. The command byte itself appears only in the tables that list the codes.
