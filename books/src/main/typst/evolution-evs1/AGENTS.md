# Evolution EVS-1 Sysex Format Reference

Amber book of `books/`, in `evolution-evs1/`, text in English, PDF
`evolution-evs1-sysex-guide.pdf`. This file does not repeat what `books/AGENTS.md` says (layout,
theme, artwork, compilation): it only describes what is specific to this book.

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=evolution-evs1" package
```

## Specificity: partial manufacturer documentation

The Evolution MIDI chart gives the frame, the command letters and the block names. The offsets, the
value ranges and the behaviour of a write come from measurements on the device (OS ROM v1.4). The
`part1-hardware.typ` chapter describes the chips, the ROMs and the firmware at the hardware level:
that is the only exception. Everywhere else, the book states the behaviour of the machine, without
tools, without a listing and without a reverse engineering report.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, amber theme `#AF9E00`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, sounds/banks/groups, the offset conventions |
| `part1-hardware.typ` | Chapter 2: the 2 chips, the 2 ROMs, the firmware, what remains undocumented |
| `part1-frames.typ` | Chapter 3: the frame, the 5 command types, the device ID, the real-time bytes |
| `part1-encodings.typ` | Chapter 4: the 2 nibbles, the wire byte size, the checksum |
| `part1-parameter.typ` | Chapter 5: the Parameter Change, the parameter numbers, writing a name |
| `part1-bulk.typ` | Chapter 6: the 8 dump modes, the requests, receiving a dump |
| `part1-remote.typ` | Chapter 7: Remote Buttons and Error |
| `part2-layout.typ` | Part II, chapter 1: the 138 bytes of the sound, the name, the map of the 128 parameters |
| `part2-envelopes.typ` | Chapter 2: the 4 envelopes, rate, level, the 2 flags, the 2 nodes |
| `part2-lfos.typ` | Chapter 3: the 2 LFOs and the 9 waveforms |
| `part2-modulation.typ` | Chapter 4: the 4 slots and the 5 depth sources |
| `part2-nodes.typ` | Chapter 5: the algorithm, the transposition, the 10 node pairs |
| `part2-algorithms.typ` | Chapter 6: the 28 algorithms, 1 section each (diagram, description, C listing) |
| `part3-groups.typ` | Part III, chapter 1: the 82 bytes of the group, the active sources, the current group |
| `part3-utility.typ` | Chapter 2: the 7 global settings |
| `part3-program-change.typ` | Chapter 3: the 128-byte program change table |
| `part4-leds.typ` | Part IV, chapter 1: the LED state and the 8 segments |
| `part4-examples.typ` | Chapter 2: the real frames of the common operations |
| `part4-editor.typ` | Chapter 3: the Atari and Windows editors, the pages of a sound, the group page, the node values |
| `assets/` | Pictures and captures of the chapters (`evs1-board.jpg`, `evs1-editor-01.jpg`, `evs1-editor-02.jpg`) |
| `assets/algorithms/` | The 28 algorithm diagrams from the manual, `01-fm1.svg` to `28-pmfb.svg` |

The header comment of `main.typ` repeats this list: keep the 2 in sync.

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The EVS-1 protocol | 1 Overview, 2 The hardware, 3 MIDI frames, 4 Value encodings, 5 Parameter change, 6 Bulk dumps and requests, 7 Remote buttons and errors |
| II. The sound | 1 Sound layout, 2 Envelopes, 3 LFOs, 4 Modulation, 5 Nodes and algorithm, 6 The algorithms |
| III. Banks, groups and settings | 1 Groups, 2 Utility settings, 3 Program change table |
| IV. Front panel and examples | 1 Front panel LEDs, 2 Example frames, 3 The editors |

Chapter 1 of part II establishes the 2-offset rule; the following chapters refer to it.

## Helpers of `lib.typ`

| Helper | Usage |
|--------|-------|
| `ptable(..)` | Parameter table, 8.5pt body, grey header. Same arguments as `table` |
| `head(..)` | Header row of a `ptable` |
| `kfigure(..)` | Unbreakable `figure`: the caption stays with the table. For small tables |
| `cref(<label>)` | Cross-reference to a chapter of another part: prints "Part III, chapter 1", remains clickable |
| `frame(figure, ..fields)` | Bytefield with its colour legend |
| `caveat(body)` | Box for an unestablished point, or for a write that damages the memory |

## Vocabulary

- *sound*: a patch, 138 bytes (10-byte name + 128 parameters). Sounds `0-19` = user, `20-97` =
  factory, `98-99` = PCM drum kits.
- *bank*: a MIDI part, never a set of presets (the sound memory is a flat list of 98 numbers). 8 banks
  per group, each with its sound, its channel, its volume, its pan…
- *group*: the multitimbral setting of the 8 banks (the equivalent of a *multi* or a *performance*),
  82 bytes = 9 arrays of 8 + a 10-byte name.
- *utility*: the global 7-byte block, the only one a Bulk Dump writes safely.
- *current group* / *stored group*: the group being played, and the one stored under the same number.
- *parameter offset* (`oo`) / *dump offset*: the offset of a Parameter Change, and its position in
  the dump, plus `0x0A`.
- *logical byte* / *wire byte*: the 8-bit value, and the 2 nibbles that carry it.

## Rules specific to this book

- After a parameter table, do not re-enumerate the fields in a compact paragraph: 1 bullet list per
  idea (names, reading values, limits), and bullets in the box too when it lists 3 points or more.
- The *The algorithms* chapter comes from `Analysis/EVS-1-algorithms.c` (translated to English): one
  section per algorithm, manual diagram + description + C listing. The sections are numbered 6.1 to
  6.28, like the editor (field index + 1); the header row of each section gives the field value
  (`0`-`27`). The `part2-algorithms.typ` file is generated once and then edited by hand.
- Section titles keep the code alone (`FM1`, `PMFM2`, `PM + NOISE`). The algorithm name opens
  **every** *Description* ("Formant. OSC1…", "Amplitude modulation. OSC1…"), and the chapter's opening
  table gives the 28 names. The names come from the official editor, but normalized: no capitals,
  abbreviations written out (`AMP MODULATION` → *Amplitude modulation*, `PMFB - Phase Mod+FB` →
  *Phase modulation + feedback*). Acronyms are spelled out 1 time, in *Overview*, section "The 28
  algorithms".
- Each algorithm section has 3 unnumbered subheadings (`algosub`): *Description* (prose + index,
  descriptor, counters, outputs), *Nodes* (list of the diagram nodes with their role) and *Pseudo
  code* (the C listing). The manual diagram is on the left, the description on the right.
- The introduction common to the algorithms (the `0x6A` field, the 28 fixed programs, the diagram
  convention, the editor numbering) is in *Overview*, section "The 28 algorithms". Chapter 6 keeps only
  the summary table and the 28 sections: do not repeat it there.
- The *The hardware* chapter is the only exception to the principle "describe the device, not the
  investigation": it discusses the chips, the ROMs and the firmware at the hardware level, without
  tool names, without a listing and without internal storage details (no XDATA map, no paging).
- The word *bank* never designates a set of presets: on the EVS-1 it is a MIDI part. The Overview
  chapter announces it once, in a `caveat`, with the standard vocabulary (16 voices, 8 multitimbral
  parts); the other chapters use the word without redefining it.
- A *group* is first presented as the multitimbral setting of the 8 parts, then as an 82-byte block.
  Never assume the words *bank* and *group* are known in an introductory sentence.
- The *Device ID* is a byte of the utility block (`0-16`): `0` turns off the filter (OMNI), `1-16` is
  the nibble ID plus 1. The frame nibble ranges from `0` to `15`; it can therefore never be `16`.
  Never present this field as a MIDI channel.
- The images of `assets/` keep their provenance in a footnote attached to the caption, never as a
  credit in the body of the text. The PCB photo is `evs1-board.jpg` (deep!sonic), the Windows editor
  captures are `evs1-editor-01.jpg` and `evs1-editor-02.jpg` (deep!sonic), the Atari editor capture is
  `evs1-editor-atari.png` (rolamtech.com, under Steem).
- The amber theme uses `#AF9E00` and its own seed (`themes.amber.seed: 199`); do not reuse a seed from
  another book.
- A single offset rule is stated in part II: dump offset = parameter offset + `0x0A`. The
  manufacturer's name numbering (`0x80` to `0x89`) is cited only there.
- The tables of part II have the 2 columns `oo` and `Dump`; no other section repeats the
  correspondence.
- A signed value is always given with its sign; two two's complement examples are enough, the encoding
  is not explained again in every chapter.
- The depth of the sources and the transposition use the same signed encoding: do not describe two's
  complement twice.
- Writing a sound goes through the Parameter Change. The dump of a sound is rejected (error `00`) and
  the dump of a group is ignored: the book says it once, chapter 5 of part I, and refers to it.
- The algorithm is an index from `0` to `27` in a ROM table; no block carries a micro-instruction. A
  `caveat` warning recalls that a value `≥ 28` makes the 8 banks mute or noisy.
- Sound numbers `98` and `99` do not answer: the useful range is `0-97`.
- The frame examples are real (OS ROM v1.4, OMNI system channel). An answer that is too long is never
  copied in full: the book gives its head and its tail.
