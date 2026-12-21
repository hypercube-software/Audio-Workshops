# Yamaha CS1x Sysex Format Reference

Cobalt book of `books/`, id `yamaha-cs1x`, theme `cobalt`, text in English, PDF
`yamaha-cs1x-sysex-guide.pdf`.

## Shared XG chapters

The XG part of this book is not local: it calls `xg-core(xg-profile-cs1x)` from
`../common/xg/xg-core.typ` after `#part("XG")` in `main.typ`. `xg-core.typ` holds the early XG
subset implemented by the CS1x: frames and commands, XG System, System Information, Effect 1
(Reverb, Chorus, Variation), the base Multi Part block, the base Drum Setup block and the XG
channel messages. The CS1x data (block lists, effect type lists, effect parameter table, defaults)
lives in `../common/xg/profile-cs1x.typ`. It imports only `../common/xg/lib.typ` and
`../common/settings.typ`, and its labels start with `chap-xg-`.

The later XG additions live in `../common/xg/xg-v132.typ` (XG Specifications V1.32) and
`../common/xg/xg-v200.typ` (v2.00). They are not included by this book: the CS1x does not implement
those features, so the PDF never exposes them. The CS2x book uses the same `xg-core.typ` with
`profile-cs2x.typ` and documents its own extension blocks locally. Never add a >= V1.32 feature to
`xg-core.typ` or to a CS1x chapter.

## Shared GS chapter

The GS part of this book is shared with other books in `../common/gs/`. The CS1x calls
`gs-core(gs-profile-cs1x)` from `gs-core.typ`: it documents the GS v1 (SC-55) subset of the
GS mode (GS Reset, 16 parts, 579 normal voices, 10 drum sets). The CS1x data lives in
`../common/gs/profile-cs1x.typ`. It does not answer GS RQ1 requests, and its Data List documents no
GS parameter block.

`gs-v1.typ` holds the rest of the GS v1 baseline (RQ1/DT1 parameter map,
channel messages, Patch Common, Reverb, Chorus, part parameters, drum setup,
legacy bulk). `gs-sc88.typ` and `gs-sc88pro.typ` hold the `[88]` and `[Pro]`
additions. Those files are not included by this book: never add a feature
outside `gs-core.typ` to the CS1x PDF.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, cobalt theme, `include` list |
| `lib.typ` | Re-exports the shared XG helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: data model, protocol families, scope, conventions |
| `part1-history.typ` | Chapter 2: Yamaha Europe, the dance market, the CS1x line |
| `part1-hardware.typ` | Chapter 3: AWM2 hardware, mainboard, controls, memories |
| `part1-midi-protocol.typ` | Chapter 4: CS1x native frames, commands, universal messages |
| `part1-encodings.typ` | Chapter 5: 7-bit constraint, nibbles, Detune and Master Tune |
| `part1-modes.typ` | Chapter 6: modes, Bank Select, GM reset values, selection domains |
| `part2-addressing.typ` | Part II, chapter 1: Performance memory map and edit buffer / User destinations |
| `part2-system.typ` | Chapter 2: CS1x System block at `0x500000` |
| `part2-common.typ` | Chapter 3: Performance Common structure and arpeggiator |
| `part2-effects.typ` | Chapter 4: Performance Effects structure |
| `part2-controllers.typ` | Chapter 5: Performance Controllers structure |
| `part2-layers.typ` | Chapter 6: Performance Layer structure |
| `part5-examples.typ` | Part V, chapter 1: complete messages |
| `part5-cautions.typ` | Chapter 2: cautions and size discrepancies |
| `part6-voice-catalogs.typ` | Part VI, chapter 1: Performances; chapter 2: Layer voices; chapter 3: Drum maps |
| `assets/cs1x-front.jpg` | Front view in Overview, cropped from Audiofanzine |
| `assets/gert-drogemueller.jpg` | Portrait of Gert Drögemüller in History, from YouTube |
| `assets/cs1x-side-logo.jpg` | CS1x left side in History |
| `assets/cs1x-inside.jpg` | Inside view in Hardware |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 History, 3 Hardware, 4 MIDI Protocol, 5 Value encodings, 6 Modes and Bank Select |
| II. Performance mode | 1 Performance memory map, 2 CS1x System, 3 Performance Common, 4 Performance Effects, 5 Performance Controllers, 6 Performance Layers |
| III. XG | Shared chapters from `common/xg/xg-core.typ` (XG Protocol, XG System, XG System Information, XG Effects, XG Multi Part, XG Drum Setup, XG Channel Messages) |
| IV. GS mode | Shared chapter from `common/gs/gs-core.typ` (GS Mode) |
| V. Transfers and examples | 1 Complete messages, 2 Cautions |
| VI. Voice catalogs | 1 Performances, 2 Layer voices, 3 Drum maps |

## Vocabulary

- *Performance*: 1 sound made of up to 4 Layers.
- *Layer*: 1 of the 4 voices of a Performance.
- *current Performance*: the working Performance, edited in place.
- *User Performance*: 1 of 128 stored Performances.
- *Multi Play*: 16-part mode on 16 MIDI channels.
- *native protocol*: Yamaha model ID `4B`.
- *XG*: Yamaha model ID `4C`.

## Rules specific to this book

- The CS1x native blocks and the XG blocks are both documented; keep the address spaces on their
  own chapters. The XG part is shared and stays in `common/xg/`.
- The CS1x has no Voice mode: the PRE voices are selected only inside the 3 fields of a Performance
  Layer. The Performance tables give real Bank Select and Program Change messages; the Layer voice
  tables give the internal Layer bytes `Voice Bank Number MSB`, `Voice Bank Number LSB` and
  `Voice Number`.
- The CS1x System defaults are the values read back from the instrument (reserved bytes `40`, `01`,
  `00`, `01`; FV CC11; Knob 1–6 CC73/72/17/74/71/18), not the conflicting Data List column.
- The Velocity Curve has 6 values `00` to `05`; larger values read back `05`.
- The XG Drum Setup note range is `0D` to `5B`; `3nrr00` has 2 setups on the CS1x.
- The XG System block is 7 bytes and the System Information Model Name is 14 bytes plus 2 reserved
  bytes. The Data List prints `6`, `F` and "XG Support Level" in error.
- The CS1x Native Dump Request answer is a `DMP_BLOCK` message; its data starts at offset 9.
- `cs1x-front.jpg` is cropped from Audiofanzine, `gert-drogemueller.jpg` comes from YouTube, and
  the 2 Wikimedia Commons photos (`cs1x-side-logo.jpg`, `cs1x-inside.jpg`) are CC BY-SA and used
  unmodified.
