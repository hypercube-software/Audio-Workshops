# Yamaha TQ-5 Sysex Format Reference

Magenta book of `books/`, id `yamaha-tq5`, text in English, PDF
`yamaha-tq5-sysex-guide.pdf`.

## Specificity: a family protocol and a sequencer

The TQ-5 is the desktop module of the YS200, YS100 and B200 family. The book documents the protocol as
the family contract: the type codes, the 4 voice blocks and the universal names reach the keyboard
models in the same way.

The type code of the voice is `12`, not `42`. The book states the rule once, in the MIDI Protocol
chapter, and never presents the group byte of the older 4-operator instruments as the type code.

The VMEM bulk always carries 32 user voices, whatever the selected bank and voice, and its byte count
is a fixed value. The 100-voice backup is the 4-message panel bulk at the voices 0, 25, 50 and 75.

The sequencer is a container of its own: ASCII hexadecimal, packets of 256 binary bytes, a repeated
header outside the checksum. The book separates the NSEQ framing from the decoded track stream and
from the 38-byte song data.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, magenta theme `#C2277E`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`, `byte-ruler`, `row-offsets`) |
| `part1-overview.typ` | Part I, chapter 1: the data model, the 4-operator voice, the sequencer, the scope |
| `part1-history.typ` | Chapter 2: Chowning and FM, the DX7, the 4-operator family, the TQ-5 |
| `part1-hardware.typ` | Chapter 3: the 6803, the YM2414B, the SRAM, the polyphony, the family |
| `part1-frames.typ` | Chapter 4: the commands, the type codes, the checksum, the switch remote |
| `part1-addressing.typ` | Chapter 5: the edit buffer, the 100 voices, the panel bulk, the memory protect |
| `part2-vced.typ` | Part II, chapter 1: the 93-byte VCED block |
| `part2-vmem.typ` | Chapter 2: the 128-byte VMEM block and the 91 useful bytes |
| `part2-additional.typ` | Chapter 3: the 23-byte ACED and the 10-byte ACED2 |
| `part3-system.typ` | Part III, chapter 1: the 100-byte system setup and the switches |
| `part3-effects.typ` | Chapter 2: the 3-byte EFEDS block |
| `part3-sequencer.typ` | Chapter 3: the NSEQ container, the track stream, the song data |
| `part4-transfers.typ` | Part IV, chapter 1: the requests and the composite names |
| `part4-examples.typ` | Chapter 2: complete messages |
| `part4-cautions.typ` | Chapter 3: the points that lose data or a transfer |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 A short history, 3 Hardware, 4 MIDI Protocol, 5 Addressing and memories |
| II. The voice | 1 VCED block, 2 VMEM block, 3 Additional voice blocks |
| III. System, effects and sequencer | 1 System setup, 2 Effect block, 3 Sequencer |
| IV. Transfers | 1 Bulk requests, 2 Complete messages, 3 Cautions |

## Vocabulary

- *VCED*: the 93-byte voice block in the edit buffer.
- *VMEM*: the stored voice, 128 bytes of which 91 are used, 32 voices per bulk.
- *ACED*: the 23-byte block of additional voice parameters.
- *ACED2*: the 10-byte block of after touch settings.
- *EFEDS*: the 3-byte effect block.
- *system setup*: the 100-byte block of system settings and the 8 instruments.
- *song data*: the 38-byte block of track and song settings.
- *NSEQ*: the sequence container, ASCII hexadecimal, 256 binary bytes per packet.
- *type code*: the byte that follows the class byte in a parameter change (`12`, `13`, `10`, `24`).
- *command name*: `CMD_PARAM`, `CMD_BULK`, `CMD_REQUEST` for the 3 commands.

## Rules specific to this book

- The voice type code is `12`; the additional voice type code is `13`. The book never writes `42`.
- The VMEM byte count is the fixed value `20 00`; it is a constant, not the payload size.
- A universal block always carries its 10-character name, and the checksum covers the name.
- The 100 voices are read as 4 VMEM messages of the panel bulk, at the voices 0, 25, 50 and 75; the\n  messages overlap, and a backup keeps each voice once.
- The effect and the system setup are written through their bulks; the parameter change is not
  routed to them.
- The sequencer has 2 containers: the NSEQ sequence and the 38-byte song data. The book describes
  them in the same chapter and distinguishes them by their framing.
- The examples use channel 1 (`n` = 0). A real channel replaces the low nibble in the same position.
