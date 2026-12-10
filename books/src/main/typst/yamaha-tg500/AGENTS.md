# Yamaha TG-500 Sysex Format Reference

Slate book of `books/`, id `yamaha-tg500`, text in English, PDF
`yamaha-tg500-sysex-guide.pdf`.

## Specificity: 2 generation units behind 1 voice

The TG-500 is organised around 2 AWM2 generation units, A and B, of 32 notes each. The wave number
selects the unit; no SysEx parameter carries it. The book states the consequence once: a normal
voice, built on 1 wave, is capped at 32 notes, and a performance reaches 64 notes only when its
layers use both units.

The instrument keeps 2 independent edit buffers, one normal voice and one drum voice. The book makes
the pair explicit, because a backup or a restore that covers one leaves the other behind.

The drum voice answer carries `7F 00` in its memory fields whatever the number of the request: the
identifier `0065DR` identifies the block. The book repeats that rule in the drum chapter and in the
cautions, and nowhere else.

The effect parameters are stored in fixed slots permuted by the effect type, with 24 permutations
over the 90 types. The stored value is clamped to a per-parameter maximum `M`, not rescaled.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, slate theme `#5B7FA6`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`, `byte-ruler`, `row-offsets`) |
| `part1-overview.typ` | Part I, chapter 1: the 2 generation units, the data model, the edit buffers, the scope |
| `part1-history.typ` | Chapter 2: the AWM2 engine, the SY77, the SY85 and the TG500, the studio, the end of the SY line |
| `part1-hardware.typ` | Chapter 3: the CPUs, the wave ROM, the memories, the polyphony, the SY85 |
| `part1-frames.typ` | Chapter 4: the frame families, the bulk header, the checksum, the controllers |
| `part1-addressing.typ` | Chapter 5: the memory types, the banks, the play modes, the program change mode |
| `part2-voice.typ` | Part II, chapter 1: the 206-byte normal voice and its regions |
| `part2-wave-pitch.typ` | Chapter 2: the wave, the pitch, the level and the controllers |
| `part2-envelope-filter.typ` | Chapter 3: the pitch envelope, the LFO, the AEG, the filter and the FEG |
| `part2-drum.typ` | Chapter 4: the 675-byte drum voice, its keys and its 2 edit buffers |
| `part2-performance.typ` | Chapter 5: the 256-byte performance and its 4 layers |
| `part2-multi.typ` | Chapter 6: the 254-byte multi and its 16 instruments |
| `part2-setup.typ` | Part III, chapter 1: the 32 setup bytes and the program change table |
| `part2-effects.typ` | Chapter 2: the 91 effect types, the 24 permutations and the clamped value |
| `part3-transfers.typ` | Part IV, chapter 1: the requests, the bulk reception, the SDS |
| `part3-examples.typ` | Chapter 2: complete messages and frame lengths |
| `part3-cautions.typ` | Chapter 3: the points that lose data or a transfer |
| `assets/` | Photographs: the TG-500 in Overview, the SY85 in History, the board in Hardware |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 A short history, 3 Hardware, 4 MIDI Protocol, 5 Addressing and play modes |
| II. The normal voice | 1 Voice block, 2 Wave, pitch and controllers, 3 Envelopes, filter and LFO, 4 Drum voice, 5 Performance, 6 Multi |
| III. Setup and effects | 1 Setup and program change table, 2 Effects |
| IV. Bulk transfers | 1 Bulk transfers, 2 Complete messages, 3 Cautions |

## Vocabulary

- *generation unit*: 1 of the 2 AWM2 engines, A and B, 32 notes each.
- *normal voice*: 1 wave, 1 filter, 2 envelopes and 1 LFO, 206 bytes, bulk `0065VC`.
- *drum voice*: 49 keys, 675 bytes, bulk `0065DR`, memory number 63.
- *performance*: 4 layers, 256 bytes, bulk `0065PF`.
- *multi*: 16 instruments, 254 bytes, bulk `0065MU`, 16 multis.
- *setup*: 32 bytes of system settings and 256 bytes of program change table, bulk `0066SY`.
- *edit buffer*: the working area (`tt` = `7F`); a *memory* is a stored location.
- *bulk offset*: the position of a byte in the data block, from 0 to `L − 1`.
- *parameter address*: the 14-bit value carried by a parameter change, written `p` in the tables.
- *command name*: `CMD_PARM` for a parameter change, `CMD_BULK` for a dump, `CMD_REQUEST` for a request.

## Rules specific to this book

- The 3 message classes are named `CMD_PARM`, `CMD_BULK` and `CMD_REQUEST` in prose; their bytes
  appear only in the table that lists the frame families.
- A table of the voice gives the bulk offset and the parameter address in 2 columns. A parameter
  without an address exists in the bulk only.
- The effect parameter tables give the slots in the identity order. The 24 permutations are listed
  once, in the Effects chapter.
- The drum voice and the normal voice have separate edit buffers. A backup covers both; the book
  says it once and refers to it afterwards.
- The multi is auto-stored when the play mode is left. A caveat marks the consequence in the Multi
  chapter and in the cautions.
- The effect value is `min(v, M)` on the stored byte. A time or a frequency is a table index; the
  book gives the displayed range and says that the stored value is an index.
- The examples use device 1 (`n` = 0). A real device number replaces the byte in the same position.
