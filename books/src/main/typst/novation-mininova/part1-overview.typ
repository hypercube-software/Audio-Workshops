#import "../common/settings.typ": *
#import "lib.typ": *

#part("The MiniNova protocol")

#chapter("Overview", l: "chap-overview")

The Novation MiniNova is a compact 37-note synthesizer built on the UltraNova engine. It has 3 oscillators, 2 filters, 6 envelopes, 3 LFOs, 5 effect slots, a 12-band vocoder with VocalTune and 18 voices of polyphony. This guide describes its SysEx protocol: the patch and settings blocks, the system messages, the checksums, the firmware update container and the complete Control Change and NRPN tables.

#figure(
  image("assets/mininova.png", width: 90%),
  caption: [The MiniNova],
)

Novation publishes a MIDI implementation chart and an Extended CC & NRPN chart for the MiniNova. The charts document the MIDI channels, the controllers and their ranges. The SysEx message format, the 512-byte patch block, the global settings block, the checksums and the update container are not part of those documents; this guide describes them from the instrument and its official editor.

== Sources

The controller list of Part IV restates the official *Novation MiniNova Extended CC & NRPN* chart, version 0002. The patch parameter names, offsets and value ranges follow the official MiniNova Editor parameter definitions and the public web editor. The hardware chapter uses the *MiniNova User Manual* version 1.01 and the Novation product history.

The official documents remain the reference for the displayed labels and the ranges shown on the instrument. This guide organises their data for implementers and adds the message format, the block map and the checksum algorithm.

== Disclaimer

This document is *not* an official Novation documentation. *Novation* and *MiniNova* are trademarks of their respective owners.

Parts of this document were generated with the help of AI agents. Although the author has reviewed and tested the information, it may contain errors, omissions or misinterpretations, including in field offsets, sizes, value ranges or encoding rules.

*Use this information at your own risk.* Sending incorrect or malformed data to a synthesizer through SysEx can overwrite your patches, put the unit in an unexpected state, or in the worst case damage the hardware. The author accepts no responsibility for data loss, malfunction or damage to any device resulting from the use of the information contained in this document. Always back up your data before sending anything to your instrument, and test on a non-essential patch first.

== The instrument model

The MiniNova organises its data in 6 kinds of objects:

- A *Single patch* occupies a 512-byte block and travels in a 526-byte SysEx message. The instrument stores 3 banks of 128 patches, banks A to C (384 slots).
- The *edit buffer* is the working patch. A write to the edit buffer changes the sound at once and is lost at power-off.
- A *slot* is a bank location. A write to a slot replaces the patch at that bank and program number.
- The *global settings* are a 32-byte block inside a 46-byte message.
- The *patch metadata* message carries the name, the category, the genre and the Chorder Transpose value of a stored patch or of the edit buffer.
- The *device status* and the *panel control* messages carry the protection state, the MIDI channel, the local state and a UI indicator bit.

A patch is addressed by a bank `01` to `03` and a program `00` to `7F`. The edit buffer uses bank `00` and program `00` in its responses. The banks A, B and C are numbered `01`, `02` and `03` in the SysEx arguments.

== Scope

This guide covers the protocol of firmware 1.2.7.4 (image 1274) and the official CC/NRPN chart version 0002. A second unit running OS 1.1.6.9 reports the same messages, the same patch block and the same controller table for the operations described here.

The guide focuses on the protocol. The owner's manual describes how each parameter affects the sound and how the front-panel menus are organised. The official editor's XML definitions are the reference for the parameter names used in the patch map.

== Conventions

A byte is always written as 2 hexadecimal digits in a code font: `F0`, `7F`, `12`. A field that spans several bytes keeps its spaces in a message and in a table: `00 2A`.

An *offset* is hexadecimal. This guide uses 2 bases:

- A *message offset* is relative to the start of the complete SysEx message, whose first byte `F0` is at `0x00`.
- A *block offset* is relative to the start of the 512-byte patch block, whose first byte is transmitted at message offset `0x0D`. The block offset is the message offset minus `0x0D`.

The patch tables give both offsets in adjacent columns.

A *value* is written in decimal when it is the number shown by the instrument or sent by a controller, and in hexadecimal when it is the encoded byte. A bipolar field stores its value around a centre: `64` (`0x40`) is 0 for most parameters, and the table gives the bias to apply to the raw byte.

== Values wider than a byte

A MIDI data byte carries 7 bits: bit 7 is always `0`, and every byte between `F0` and `F7` is at most `0x7F`. The MiniNova uses 3 forms for values wider than 7 bits:

- *Split*: the value is cut over 2 bytes, 7 bits in each, most significant first. The Clock BPM field uses a 14-bit pair of this form.
- *5-byte word*: a 32-bit checksum is split into a 4-bit high nibble, then 4 groups of 7 bits.
- *Bit stream*: the 32 bytes of a firmware update block are packed into 37 7-bit bytes.

#cref(<chap-encodings>) gives the 3 forms. A value that the instrument displays as a number, such as a controller value, stays within 0 to 127 or travels as a 14-bit NRPN, described in #cref(<chap-remote>).
