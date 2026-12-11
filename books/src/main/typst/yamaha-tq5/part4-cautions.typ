#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The points below lose data or a transfer. They follow from the messages and from the memories described in
the previous chapters.

== The identifiers

- The type code of the voice is `12`, not `42`. A message written with `42` is ignored.
- The type code of the additional voice is `13`.
- The 3 commands share the channel nibble. The receive channel is used by a request and by a
  parameter change, the transmit channel by a dump.

== The byte count

- The byte count is a 14-bit value on 2 bytes of 7 bits. A universal count includes the 10 name
  characters.
- The VMEM count is the fixed value `20 00`, i.e. 8192 in 14 bits, for a payload of 4096 bytes. A tool
  keeps the field as it is.
- The NSEQ count `04 0A` is per packet: it covers the 10 name characters and the 512 ASCII characters,
  not the whole sequence.

== The checksum

- The checksum covers the name and the data, not the message header.
- A universal block carries the name in its checksum; the VCED and VMEM carry the data only.
- The instrument accepts a block whose checksum is valid as a write; it emits no error for a wrong
  checksum. A tool verifies the checksum after a read and recomputes it before a write.

== The voice

- VCED carries 93 bytes, 1 per parameter; VMEM carries 128 bytes per voice, of which 91 are used.
- The operator order is OP4, OP2, OP3, OP1 in both formats.
- The operator on/off switch is the parameter 93: it is outside the 93-byte VCED block.
- The VCED, ACED and ACED2 blocks describe the edit buffer together. A backup reads all of them.
- The system parameters 0 to 95 are not effective through a parameter change: write the system bulk.

== The memories

- The VMEM reads and writes the user voices 0 to 31, whatever bank and voice are selected.
- The complete 100-voice memory needs the 4 messages of the panel bulk, at the voices 0, 25, 50 and 75.
- The memory protect `MLOCK` blocks the VMEM write and leaves the edit-buffer writes active.

#caveat[
  A restore of 32 user voices while `MLOCK` is 1 is ignored without a message. Read the block back to
  confirm the write.
]

== The effect and the system

- The effect has no parameter change: write the EFEDS bulk.
- The system setup and the 8 instruments are written through the system bulk.
- The master tuning is the only system parameter with a parameter change: type 10, parameter 123, 2 data
  bytes.

== The sequencer

- The sequence is ASCII hexadecimal, in packets of 256 binary bytes.
- Each packet repeats the 12-byte header, and the repeated header is outside the checksum.
- The NSEQ is requested by its universal name; the direct request `0A` receives no answer.
- The remote switch and the SysEx writes are ignored in sequencer mode. The REC, START and STOP buttons are
  physical.

== The remote switch

- The parameter is the switch number plus 91. The switch 127 resets the instrument.
- The remote switch returns no answer.
- The remote switch is received on any receive channel.

== The large messages

A VMEM message of 4104 bytes needs a receive buffer of at least 4104 bytes. The NSEQ message grows with the
song; a tool reads the messages until the final `F7` and decodes each packet.

== The family

The TQ-5 and the YS200 share the protocol. A librarian that targets the TQ-5 also reaches a YS200, and
the reverse. The models of the family differ in their physical controls, not in the messages.
