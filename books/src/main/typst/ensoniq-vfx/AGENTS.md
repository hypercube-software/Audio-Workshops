# Ensoniq VFX Sysex Format Reference

Teal book of `books/`, id `ensoniq-vfx`, text in English, PDF `ensoniq-vfx-sysex-guide.pdf`.

## Specificity: 3 blocks and the TRANSWAVE

The VFX is a 61-key synthesizer of 1989: 21 voices, 109 waveforms, 22 effect types, a 12-track
multitimbral setup. Its protocol carries 3 blocks, which the book keeps distinct from the first
chapter:

- a *program*: a complete sound, 6 voices, 530 bytes;
- a *preset*: a performance of 3 programs, 48 bytes;
- a *multi*: the 12 tracks, in 623 bytes for the Multi-Set and 287 bytes for the Track Parameters.

The *TRANSWAVE* class is the signature of the instrument: 17 of the 109 waveforms (class `6`,
numbers `63` to `79`) move through their own spectrum while the note sounds.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, teal theme, `include` of the parts |
| `lib.typ` | Chapter helpers of the book |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the 3 blocks, the conventions |
| `part1-history.typ` | Chapter 2: Yannes, Mauchly and the Transwave, the Mirage, the VFX, the Fizmo |
| `part1-machine.typ` | Chapter 3: the 68000, OTIS, ESP, the memory map, the voices |
| `part1-frames.typ` | Chapter 4: the message, the device ID, the nibble encoding |
| `part1-commands.typ` | Chapter 5: the 11 command messages and the error messages |
| `part1-dumps.typ` | Chapter 6: the 6 dump types and their sizes |
| `part1-midi.typ` | Chapter 7: channels, modes, controllers, program change |
| `part2-program.typ` | Part II, chapter 1: the 530 bytes of a program |
| `part2-voice.typ` | Chapter 2: the 83-byte voice model and its packed nibbles |
| `part2-globals.typ` | Chapter 3: the 32 global bytes and the patch selects |
| `part2-preset.typ` | Chapter 4: the 48-byte preset, its mirror layout |
| `part2-multiset.typ` | Chapter 5: the 623-byte Multi-Set |
| `part2-tracks.typ` | Chapter 6: the 287-byte Track Parameters |
| `part2-parameters.typ` | Chapter 7: the 39 pages of the parameter path |
| `part2-values.typ` | Chapter 8: the names of the enumerated parameters |
| `part3-waves.typ` | Part III, chapter 1: the 109 waveforms and their 10 classes |
| `part3-effects.typ` | Chapter 2: the 22 effect types and their parameters |
| `part4-examples.typ` | Part IV, chapter 1: complete messages for the common operations |
| `part4-errata.typ` | Chapter 2: the manual errata, the limits, the versions |
| `assets/` | Pictures used by the chapters |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. Hardware and protocol | 1 Overview, 2 A short history, 3 Hardware, 4 MIDI Protocol, 5 Command messages, 6 Bulk dumps, 7 MIDI implementation |
| II. Programs, presets and multisets | 1 Program layout, 2 Voice model, 3 Program globals, 4 Preset layout, 5 Multi-Set, 6 Track Parameters, 7 Parameter map, 8 Enumerated values |
| III. Waveforms and effects | 1 Waveforms, 2 Effects |
| IV. Using the protocol | 1 Example messages, 2 Notes and errata |

Chapter 1 of part I establishes the 3 blocks; the following chapters refer to them.

## Vocabulary

- *program*: a sound of 6 voices, 530 bytes, with 1 effect.
- *voice*: 1 of the 6 voices of a program, 83 bytes.
- *preset*: a performance of 3 programs, 48 bytes.
- *multi*: the multitimbral setup of 12 tracks; the *Multi-Set* is 623 bytes and the *Track
  Parameters* 287 bytes.
- *TRANSWAVE*: a waveform whose spectrum moves between 2 wave shapes while the note sounds; class
  `6`, numbers `63` to `79`.
- *OTIS*: the sample-playback chip of the voice engine.
- *ESP*: the effects processor, an Ensoniq ES5510.
- *nibble encoding*: each 8-bit value travels as 2 MIDI bytes, high nibble first.

## Rules specific to this book

- The 3 blocks are named *program*, *preset* and *multi* everywhere; a chapter does not redefine them.
- The sizes `530`, `48`, `623` and `287` bytes are given once per block, in the chapter that describes
  it, and never repeated as a reminder.
- The TRANSWAVE is presented once, in the Overview, with its class and its numbers; the waveform
  chapter gives the table and does not explain the principle again.
- The errata chapter collects what the manual states wrongly; no other chapter repeats an errata.
