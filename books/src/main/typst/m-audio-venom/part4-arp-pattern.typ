#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Arp pattern", l: "chap-arp-pattern")

An Arp pattern is a sequence of events. The block carries 1024 useful bytes, or 1171 bytes on the
wire, inside a 1183-byte message.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Destination*], [*Message*], [*Address*]),
    [Edit buffer, Single], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `0D`, `a3` = `00`],
    [Edit buffer, part 1 to 4], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `0E` to `11`, `a3` = `00`],
    [Stored pattern], [`CMD_READ` / `DMP_DATA` type `04`], [Bank `01` to `02`, program `00` to `7F`],
  ),
  caption: [The accesses to an Arp pattern],
)

The pattern has no individual parameter access: it travels as a block. The individual Arp types
`10` to `14` address the Arp header of #cref(<chap-arp-header>), not the pattern.

== The events

A pattern covers a 2-bar sequence. It holds 256 events of 4 bytes; the first zero event,
`00 00 00 00`, marks the end of a shorter pattern.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Byte*], [*Size*], [*Field*], [*Meaning*]),
    [`0` to `1`], [2], [Timestamp], [16-bit position, 96 ticks per quarter note],
    [`2`], [1], [F2 and D2], [Bit 7 is the event type, bits 6 to 0 are data 2],
    [`3`], [1], [F1 and D1], [Bit 7 is the event type, bits 6 to 0 are data 1],
  ),
  caption: [The 4 bytes of an event],
)

The 2 type bits select the event. The 2 data fields take their meaning from that type.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*F2*], [*F1*], [*Event*], [*D1*], [*D2*]),
    [`0`], [`0`], [Note], [Note number], [Velocity],
    [`0`], [`1`], [Controller], [Controller number], [Value],
    [`1`], [`1`], [Pitch bend], [Least significant byte], [Most significant byte],
  ),
  caption: [The 3 event types of a pattern],
)

A note-off is a note event with velocity `0`. Each event carries its own timestamp; the pattern has
no header of its own.

== The block encoding

The 4-byte event is the unpacked form. The block is packed from 8 bits to 7 bits as described in
#cref(<chap-encodings>), so 1024 useful bytes become 1171 bytes on the wire.

A reader decodes the 1171 wire bytes into the 1024 bytes of the pattern, then reads the events 4
bytes at a time. A writer builds the 1024 bytes and packs them before the send.

The pattern is the longest block of the instrument. A write is acknowledged with `MSG_ACK` or
`MSG_NAK`; #cref(<chap-transfers>) gives the handshake rules.
