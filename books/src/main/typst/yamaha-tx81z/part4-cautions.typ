#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The points below lose data or a transfer. They follow from the frames and from the memories described
in the previous chapters.

== The identifiers

- The instrument has no model ID: a `F0 43 1n` message can belong to another Yamaha of the same
  family. The group, the subgroup and the size identify the object.
- The identity request has no answer. An editor does not rely on it to detect the instrument.

== The subgroups

- VCED uses subgroup `10`, ACED `11`, PCED `00` and the remote switch `11`.
- The manual prints subgroup `11` for PCED; the instrument uses `00`.
- ACED and the remote switch share subgroup `11`: the parameter number separates them (0–22 against
  64–75).
- PCED and the system parameters share subgroup `00`: the parameter number separates them (0–109
  against 123–127).

== The sizes

- The size is a 14-bit value on 2 bytes of 7 bits, high bits first: 4096 is `20 00`, not `10 00`.
- The size of a named block counts the 10 characters of the header.
- The checksum covers the header and the data, not the frame header.

== The voice blocks

- VCED and VMEM are not interchangeable: 93 bytes against 128, 1 byte per parameter against bit
  fields, OP4, OP3, OP2, OP1 against OP4, OP2, OP3, OP1.
- Receiving a VCED block alone initialises the ACED buffer with its default values.
- The VMEM block keeps 78 bytes per voice: the pitch envelope bytes 67 to 72 and the padding 84 to 127
  are not stored.
- Byte 40 of VMEM carries `SY` in bit 6, `FBL` in bits 5–3 and `ALG` in bits 2–0; bit 7 is 0.

== The performance blocks

- PMEM holds 76 bytes per performance, not 110: PCED describes the edit buffer, PMEM the stored
  form.
- The *Maximum Notes* field of an instrument is the maximum number of notes, not its voice number.
  The voice number is `MSB << 7 | Voice Number`.
- The 8 initial performances are read-only: a write to their slot in the PMEM bulk is ignored.

== The memories

- The 184 memories run from 0 to 183. The printed range 128–160 and 161–184 is off by one.
- A program change number is not a memory number: program change 0 selects I1 with the factory map
  and D1 with the second map.
- Writing the program change table requires `MLOCK` = 0. A protected table ignores the write.

== The transfer

#caveat[
  The TX-81z limits the reception rate of the SysEx messages. A single 274-byte message is accepted;
  insert a gap between 2 messages. The limit concerns the rate, not the size of a message.
]

- A dump request without an answer means a different basic channel or `SYSAVL` = 0.
- The protocol has no acknowledgement: a bulk sender counts on the answer of a dump request or on a
  read-back to check a write.
- A write to a ROM voice replaces the edit buffer only; the ROM memory keeps the factory voice.
