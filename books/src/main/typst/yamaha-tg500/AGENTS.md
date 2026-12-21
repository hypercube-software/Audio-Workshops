# Yamaha TG-500 Sysex Format Reference

Slate book of `books/`, id `yamaha-tg500`, text in English, PDF
`yamaha-tg500-sysex-guide.pdf`.

## Specificity: 2 generation units behind 1 voice

The TG-500 is organised around 2 AWM2 generation units, A and B, of 32 notes each. The wave number
selects the unit; no SysEx parameter carries it. The book states the consequence once: a normal
voice, built on 1 waveform, is capped at 32 notes, and a performance reaches 64 notes only when its
layers use both units.

The instrument keeps 2 independent edit buffers, one voice and one drum voice. The book makes
the pair explicit, because a backup or a restore that covers one leaves the other behind.

The drum voice answer carries `7F 00` in its memory fields whatever the number of the request: the
identifier `0065DR` identifies the block. The book repeats that rule in the drum chapter and in the
cautions, and nowhere else.

The effect settings have no block of their own: they occupy the start of the voice, drum voice,
performance and multi blocks. The effect parameters are stored in 8 fixed slots per effect stage; the
effect type decides which slot holds each parameter, and 24 slot orderings cover the 90 effect types. The
stored value is clamped to a per-parameter maximum `M`, not rescaled.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, slate theme `#5B7FA6`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `sref`, `frame`, `caveat`, `byte-ruler`, `row-offsets`, `bitfield-bytes`, `fx-box`, `fx-arrow`, `fx-chain`, `fx-parallel`) |
| `part1-overview.typ` | Part I, chapter 1: the 2 generation units, the data model, the edit buffers, the scope |
| `part1-history.typ` | Chapter 2: the AWM2 engine, the SY77, the SY85 and the TG500, the studio, the end of the SY line |
| `part1-hardware.typ` | Chapter 3: the CPUs, the wave ROM, the memories, the polyphony, the SY85 |
| `part1-frames.typ` | Chapter 4: the commands, the bulk header, the checksum, the controllers |
| `part1-addressing.typ` | Chapter 5: the play modes, the memory types, the banks, the program change |
| `part1-transfers.typ` | Chapter 6: `CMD_REQUEST`, the reception of `CMD_BULK` |
| `part2-voice.typ` | Part II, chapter 1: the 206-byte voice and its regions |
| `part2-effects.typ` | Chapter 2: the 91 effect types, the dynamic assignment, the clamped value |
| `part2-wave-pitch.typ` | Chapter 3: the waveform, the pitch, the level and the controllers |
| `part2-envelope-filter.typ` | Chapter 4: the pitch envelope, the LFO, the AEG, the filter and the FEG |
| `part2-drum.typ` | Chapter 5: the 675-byte drum voice, its keys and its 2 edit buffers |
| `part3-performance.typ` | Part III, chapter 1: the 256-byte performance and its 4 layers |
| `part3-multi.typ` | Chapter 2: the 254-byte multi and its 16 instruments |
| `part4-setup.typ` | Part IV, chapter 1: the 32 setup bytes and the program change table |
| `part5-sampling.typ` | Part V, chapters 1 and 2: `CMD_SDS`, the `0040SA` block, the Sector101 modules, the wave RAM |
| `part6-examples.typ` | Part VI, chapter 1: complete messages and their lengths |
| `part6-cautions.typ` | Chapter 2: the points that lose data or a transfer |
| `assets/` | Photographs: the TG-500 in Overview, the SY85 in History, the board in Hardware, the Sector101 module in Sampling |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 A short history, 3 Hardware, 4 MIDI Protocol, 5 Modes, 6 Bulk transfers |
| II. The voice | 1 Voice block, 2 Effects, 3 Waveform, pitch and controllers, 4 Envelopes, filter and LFO, 5 Drum voice |
| III. Performance and multi | 1 Performance, 2 Multi |
| IV. Setup | 1 Setup and program change table |
| V. Sampling | 1 The sampler, 2 The Sector101 modules |
| VI. Examples and cautions | 1 Complete messages, 2 Cautions |

## Vocabulary

- *generation unit*: 1 of the 2 AWM2 engines, A and B, 32 notes each.
- *voice*: 1 waveform, 1 filter, 3 envelopes and 1 LFO, 206 bytes, bulk `0065VC`. The owner's
  manual calls it the *normal voice*.
- *drum voice*: 49 keys, 675 bytes, bulk `0065DR`, memory number 63.
- *performance*: 4 layers, 256 bytes, bulk `0065PF`.
- *multi*: 16 instruments, 254 bytes, bulk `0065MU`, 16 multis.
- *setup*: 32 bytes of system settings and 256 bytes of program change table, bulk `0066SY`.
- *edit buffer*: the working area (`tt` = `7F`); a *memory* is a stored location.
- *bulk offset*: the position of a byte in the data block, from 0 to `L − 1`.
- *parameter address*: the 14-bit value carried by `CMD_PARAM`, written `p` in the tables.
- *command code*: `CMD_PARAM`, `CMD_BULK`, `CMD_REQUEST`, `CMD_MASTER`, `CMD_SWITCH`, `CMD_SDS` and
  `MSG_ACTIVE`.

## Rules specific to this book

- Write `effect type`, never `type` alone: `the 90 effect types`, `the 91 effect types`, `Effect type
  81`, `the effect type's list`. The word `type` alone stays for a data type or a field name (`Effect 1
  type`).
- `CMD_SDS` is the Sample Dump Standard, a MIDI specification; it needs the wave RAM. The sampling
  chapter states the requirement once.
- The Sector101 modules and their Engine B constraint are described once, in the Sector101 chapter.
- A table of the voice gives the bulk offset and the parameter address in 2 columns. A parameter
  without an address exists in the bulk only.
- A parameter without a CMD_PARAM address is marked `N/A`; a reserved field is marked `—`.
- The effect parameter tables give the parameter number and the block offset. The 24 slot orderings are
  numbered O01 to O24 by this guide, which states that the owner's manual gives no slot order. The
  slot orderings and the slot of each parameter are listed once, in the Effects chapter.
- The drum voice and the voice have separate edit buffers. A backup covers both; the book
  says it once and refers to it afterwards.
- The multi is auto-stored when the play mode is left. A caveat marks the consequence in the Multi
  chapter and in the cautions.
- The effect value is `min(v, M)` on the stored byte. A time or a frequency is a table index; the
  book gives the displayed range and says that the stored value is an index.
- The *Param* column is a decimal 14-bit value carried over 2 bytes of 7 bits, high bits first:
  parameter 139 is `01 0B`, never `00 8B` (`8B` is not a valid MIDI data byte).
- The examples use device 1 (`n` = 0). A real device number replaces the byte in the same position.
