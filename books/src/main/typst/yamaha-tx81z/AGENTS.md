# Yamaha TX-81z Sysex Format Reference

Crimson book of `books/`, id `yamaha-tx81z`, text in English, PDF
`yamaha-tx81z-sysex-guide.pdf`.

## Specificity: a family protocol without a model ID

The TX-81z carries no model byte and no device ID: the command and the basic channel share the third
byte. The basic channel takes the place of the device number, and it is the only field of a message
that selects the unit: 2 TX-81z on the same bus need 2 different basic channels.
The book follows the instrument where the owner's manual differs, in particular the PCED subgroup
(`00` on the instrument, `11` in the manual).

The voice travels in 2 formats: VCED, shared with the DX21, the DX27 and the DX100, and VMEM, native
to the TX-81z. ACED holds the parameters that the DX family does not have. The book keeps the 3
blocks separate and states the compatibility rule once, in the last chapter.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, crimson theme `#D02040`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `frame`, `caveat`, `byte-ruler`, `row-offsets`) |
| `part1-overview.typ` | Part I, chapter 1: the data model, the 4-operator voice, the scope, the conventions |
| `part1-history.typ` | Part I, chapter 2: Chowning and FM, the DX7, the 4-operator branch, Lately Bass |
| `part1-hardware.typ` | Chapter 3: the YM2414, the CPU, the memories, the polyphony, the interface |
| `part1-frames.typ` | Chapter 4: the 3 commands, the groups, the checksum, the remote switch |
| `part1-addressing.typ` | Chapter 5: the edit buffers, the 184 memories, the modes, the requests |
| `part2-overview.typ` | Part II, chapter 1: the 3 voice formats and the 2 edit buffers |
| `part2-vced.typ` | Chapter 2: the 93-byte VCED block and its `CMD_PARAM` |
| `part2-aced.typ` | Chapter 3: the 23-byte ACED block |
| `part2-vmem.typ` | Chapter 4: the 128-byte VMEM block and the stored voice |
| `part3-pced.typ` | Part III, chapter 1: the 110-byte PCED block |
| `part3-pmem.typ` | Chapter 2: the 76-byte PMEM block |
| `part3-system.typ` | Chapter 3: the 27-byte system block |
| `part3-effects.typ` | Chapter 4: the 55-byte effect block and the chord table |
| `part3-micro-tuning.typ` | Chapter 5: the octave and full-keyboard tables |
| `part3-program-table.typ` | Chapter 6: the program change table, its factory map and the procedure |
| `part4-requests.typ` | Part IV, chapter 1: the 10 dump requests |
| `part4-examples.typ` | Chapter 2: complete messages and their lengths |
| `part4-cautions.typ` | Chapter 3: the points that lose data or a transfer |
| `part4-dx-compatibility.typ` | Chapter 4: VCED against ACED and VMEM |
| `assets/tx81z-front.png` | The machine in Overview |
| `assets/chowning.jpg` | John Chowning in A short history |
| `assets/tx802-front.png` | The TX802 in A short history |
| `assets/tx81z-mainboard.jpg` | The main board in Hardware |
| `assets/ym2414.jpg` | The YM2414B in Hardware |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 A short history, 3 Hardware, 4 MIDI Protocol, 5 Modes (1 Single and Performance) |
| II. The voice | 1 Overview, 2 VCED block, 3 ACED block, 4 VMEM block |
| III. Performance, system and effects | 1 PCED block, 2 PMEM block, 3 System block, 4 Effect block, 5 Micro-tuning, 6 Program change table |
| IV. Transfers and compatibility | 1 Block requests, 2 Complete messages, 3 Cautions, 4 DX compatibility |

## Vocabulary

- *VCED*: the 93-byte voice block shared with the DX21, the DX27 and the DX100.
- *ACED*: the 23-byte block of the additional voice parameters of the TX-81z.
- *VMEM*: the 128-byte stored voice, 32 voices per bulk.
- *PCED*: the 110-byte performance block in the edit buffer.
- *PMEM*: the 76-byte stored performance, 32 performances per bulk.
- *memory*: 1 of the 184 targets of a program change: I1–I32, A1–D32, PF1–PF24.
- *parameter number*: the value carried by `CMD_PARAM`; it is written in decimal.
- *memory block*: 1 of the 10 data units that the instrument exchanges, named by a format byte or by
  an ASCII header.
- *block offset*: the position of a byte in a stored memory block; it is written in decimal or in hex.
- *command name*: `CMD_PARAM`, `CMD_BULK`, `CMD_REQUEST` for the 3 kinds of message.

## Rules specific to this book

- The 3 commands are named `CMD_PARAM`, `CMD_BULK` and `CMD_REQUEST` in prose; their byte (`1n`, `0n`,
  `2n`) appears only in the table that lists them.
- The parameter numbers are decimal, as the manual and the message use them. A block offset is
  decimal, except in a bytefield where it is a hex position.
- The VCED block is OP4, OP3, OP2, OP1; the VMEM block is OP4, OP2, OP3, OP1. State the order in the
  chapter that shows the map, not again in every table.
- The instrument uses PCED subgroup `00`; the book follows the instrument and notes the manual's
  `11` once, in the MIDI Protocol chapter.
- The 184 memories run from 0 to 183. The manual's printed range 128–160 / 161–184 is off by one and
  is never reused.
- A bulk size counts the 10 ASCII header characters; the checksum covers the header and the data.
- The program change table is a system block of its own, named `S1` by its header.
- The examples use channel 0. A real channel replaces the low nibble in the same position.
