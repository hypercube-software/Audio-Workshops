#import "../common/settings.typ": *
#import "lib.typ": *

#part("The Summit protocol")

#chapter("Overview", l: "chap-overview")

== Why this document?

The Novation Summit is a bi-timbral synthesizer. Its patches, its global settings and its user wavetables can be read
and written over MIDI with *SysEx* messages. The goal of this book is to describe that protocol precisely enough to
let people implement editors, librarians and backup tools for the instrument.

#figure(
  image("assets/summit-crop.jpg", width: 92%),
  caption: [The Summit#footnote[Photo: Novation.]],
)

*Novation publishes no SysEx specification for the Summit.* The owner's manual documents the front panel, and the MIDI
implementation chart documents the controllers. The command set, the patch blocks, the settings block, the wavetable
container and the encodings belong to the community documentation below.

== Sources and acknowledgements

Most of the material of this book comes from *Summit SysEx*, a community spreadsheet attributed to *SerErris* and
published on Gearspace:

#link("https://docs.google.com/spreadsheets/d/1l2pmChldan5rKX16_9F1Q6kN67XePRF1hlxebOXR3lk/edit?gid=241618355#gid=241618355")[
  Summit SysEx, by SerErris
]

That spreadsheet is the work of its author. It documents the commands, the Single and Multi patch layouts, the
settings, the controller numbers and the value tables. This book restates that material, completes it with the frame
layouts and the encodings, and organises it for implementers. The credit for the original reverse engineering belongs
to the spreadsheet's author and to the people who contributed to it.

The spreadsheet is a community document, not a Novation document. Nothing in this book has been reviewed, endorsed or
approved by Novation.

== Disclaimer

This document is *not* an official Novation documentation. *Novation* and *Summit* are trademarks of their respective
owners.

Parts of this document were generated with the help of AI agents. Although the author has reviewed and tested the
information, it may contain errors, omissions or misinterpretations, including in field offsets, sizes, value ranges
or encoding rules.

*Use this information at your own risk.* Sending incorrect or malformed data to a synthesizer through SysEx can
overwrite your patches, put the unit in an unexpected state, or in the worst case damage the hardware. The author
accepts no responsibility for data loss, malfunction or damage to any device resulting from the use of the information
contained in this document. Always back up your data before sending anything to your instrument, and test on a
non-essential patch first.

== The instrument model

The Summit organises its data in 5 kinds of objects:

- A *Single patch* is the sound of one part. It occupies 510 bytes and is stored in 4 banks of 128 patches.
- A *Multi patch* holds 2 parts, Part A and Part B. It occupies 1022 bytes and is stored in 4 banks of 128 patches.
- The *settings* are one global block. Their documented part occupies 43 bytes at the start of a 512-byte block.
- A *user wavetable* is a set of 5 frames of 256 samples. The Summit holds 10 user wavetables.
- A *bank* is a sequence of 128 complete patch frames, one after another.

A Single patch and a Multi patch have 2 destinations:

- The *edit buffer* holds the object the instrument works with. A write to the edit buffer changes the sound at once
  and is lost at power-off.
- A *slot* holds a stored object. A write to a slot replaces the patch or the multi patch at that bank and patch
  number.

A Single patch and a Multi patch have both destinations. The *settings* form 1 global set: the block is applied as soon
as it is received, and the instrument keeps that set.

A request names the edit buffer of a patch with bank `0x00` and patch `0x00`; a stored patch is named by its bank
`0x01` to `0x04` and its patch `0x00` to `0x7F`. #cref(<chap-frames>) lists the commands of the 2 destinations.

== Scope

The book covers the protocol of firmware *2.2 build 2121*. A field marked *FW 2.1+* appears from firmware 2.1; a field
marked *FW 2.0* appears from firmware 2.0.

The book focuses on the protocol. Three areas belong to other documents:

- *The FPGA*: the update container carries a command for it; this book describes the container up to that command.
- *The audio engine*: the book gives the range and the default of each field; the owner's manual describes how the
  parameter affects the sound.
- *The front-panel menus*: the owner's manual covers the menus and the display strings.

== Conventions

A byte is always written as 2 hexadecimal digits and set in a code font: `F0`, `7F`, `12`. A field that spans several
bytes keeps its spaces in a frame and in a table: `7F 40`.

An *offset* is hexadecimal and relative to the start of the object it describes: the patch block, the settings block or
the Multi block. When a field is read from a complete MIDI frame, the offset of the frame is the offset of the object
plus the position of the object in the frame. For a Single patch, the patch starts at frame offset `0x10`; for the
internal 512-byte record of the receiver, add 2 to the patch offset.

A *value* is written in decimal when it is the number shown by the instrument or sent by a controller, and in
hexadecimal when it is the encoded byte. A value that has a meaning is described by that meaning, for instance
`0x40` for the centre of a bipolar parameter.

This book names each command after the operation it performs; the table of #cref(<chap-frames>) is the reference of
those names. The command byte itself appears only in the tables that list the codes.

== The 7-bit rule

A MIDI data byte carries 7 bits, so every byte between `F0` and `F7` is at most `0x7F`. The Summit uses 3 encodings to
carry wider values:

- A value of 8 bits is split over 2 bytes: the 7 high bits in the first byte, the low bit in bit 6 of the second byte.
- A sample of 14 bits is split over 2 bytes: 7 bits of the high part, then 7 bits of the low part.
- A value that the instrument displays as a number, such as a controller value, stays within 0 to 127 or is sent as a
  14-bit NRPN.

#cref(<chap-encodings>) is the reference of the first 2 encodings. The third one belongs to MIDI and is described in
#cref(<chap-remote>).
