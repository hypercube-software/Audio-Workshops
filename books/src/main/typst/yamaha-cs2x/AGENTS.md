# Yamaha CS2x Sysex Format Reference

Steel book of `books/`, id `yamaha-cs2x`, theme `steel`, text in English, PDF
`yamaha-cs2x-sysex-guide.pdf`.

## Shared XG chapters

The XG part of this book is not local: it calls `xg-core(xg-profile-cs2x)` from
`../common/xg/xg-core.typ` after `#part("XG")` in `main.typ`. `xg-core.typ` holds the common XG
chapters: frames and commands, XG System, System Information, Effect 1 (Reverb, Chorus, Variation),
the base Multi Part block, the base Drum Setup block and the XG channel messages. The CS2x data
(block lists, effect type lists, effect parameter table, defaults, NRPN rows, Reset All Controllers
table) lives in `../common/xg/profile-cs2x.typ`. The profile imports only `../common/xg/lib.typ` and
`../common/settings.typ`, and the labels start with `chap-xg-`.

The optional blocks that the CS2x implements are local to this book, in
`part3-xg-extensions.typ`: the Multi Part extension, sub-block, EQ and HPF blocks, and the Drum
Setup EQ, HPF and Velocity blocks. The CS2x does not implement the rest of XG Specifications
V1.32 or v2.00 (Multi EQ, Effect 2 and Insertion effects, Display Data, AD Part, VL Multi Part);
`xg-v132.typ` and `xg-v200.typ` are therefore not included.

## Shared GS chapter

The GS part is shared with other books in `../common/gs/`. This book calls
`gs-core(gs-profile-cs2x)`: `gs-core.typ` documents the GS v1 (SC-55) subset of the GS mode
(GS Reset, 16 parts, 614 normal voices, 10 drum sets). The CS2x does not answer GS RQ1 requests,
and its Data List documents no GS parameter block. `gs-v1.typ`, `gs-sc88.typ` and `gs-sc88pro.typ`
are not included.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, steel theme, `include` list |
| `lib.typ` | Re-exports the shared XG helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: data model, protocol families, scope, conventions |
| `part1-history.typ` | Chapter 2: Yamaha Europe, the CS line, the CS2x |
| `part1-hardware.typ` | Chapter 3: AWM2 hardware, mainboard, controls, memories |
| `part1-midi-protocol.typ` | Chapter 4: CS2x native frames, commands, CS1x compatibility, universal messages |
| `part1-encodings.typ` | Chapter 5: 7-bit constraint, nibbles, Detune and Master Tune |
| `part1-modes.typ` | Chapter 6: modes, Bank Select, GM reset values, selection domains, bank lists |
| `part2-addressing.typ` | Part II, chapter 1: Performance memory map and Current / User destinations |
| `part2-system.typ` | Chapter 2: CS2x System block at `0x500000` |
| `part2-common.typ` | Chapter 3: Performance Common structure and arpeggiator |
| `part2-effects.typ` | Chapter 4: Performance Common FX structure |
| `part2-controllers.typ` | Chapter 5: Performance Common CC structure |
| `part2-layers.typ` | Chapter 6: Performance Layer structure |
| `part3-xg-extensions.typ` | Part III, chapter 8: XG Multi Part extensions; chapter 9: XG Drum Setup extensions |
| `part5-examples.typ` | Part V, chapter 1: complete messages |
| `part5-cautions.typ` | Chapter 2: cautions and Data List discrepancies |
| `part6-voice-catalogs.typ` | Part VI: Performances, PRE00 to PRE20 voices (1 chapter per bank), XG voices, GS voices, Drum maps |
| `assets/cs2x-front.png` | Cutout of the CS2x in Overview, from a YouTube video thumbnail |
| `assets/cs1x-front.jpg` | The CS1x predecessor in History |
| `assets/cs2x-mainboard.jpg` | Enhanced crop of the CS2x mainboard in Hardware |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 History, 3 Hardware, 4 MIDI Protocol, 5 Value encodings, 6 Modes and Bank Select |
| II. Performance mode | 1 Performance memory map, 2 CS2x System, 3 Performance Common, 4 Performance Common FX, 5 Performance Common CC, 6 Performance Layers |
| III. XG | Shared chapters from `common/xg/xg-core.typ` (XG Protocol, XG System, XG System Information, XG Effects, XG Multi Part, XG Drum Setup, XG Channel Messages), 8 XG Multi Part extensions, 9 XG Drum Setup extensions |
| IV. GS mode | Shared chapter from `common/gs/gs-core.typ` (GS Mode) |
| V. Transfers and examples | 1 Complete messages, 2 Cautions |
| VI. Voice catalogs | 1 Performances, one chapter per PRE bank (PRE00 to PRE20), then XG voices, GS voices, Drum maps |

## Vocabulary

- *Performance*: 1 sound made of up to 4 Layers.
- *Layer*: 1 of the 4 voices of a Performance.
- *current Performance*: the working Performance, edited in place.
- *User Performance*: 1 of 256 stored Performances in User Bank 1 or User Bank 2.
- *Multi Play*: 16-part mode on 16 MIDI channels.
- *native protocol*: Yamaha model ID `63`.
- *CS1x compatibility*: Yamaha model ID `4B`, receive only.
- *XG*: Yamaha model ID `4C`.
- *GS*: the GS mode of the CS2x. The name TG300B appears only in the Overview, where the Yamaha
  documentation name is introduced; use *GS* in every other chapter.

## Rules specific to this book

- The CS2x native blocks and the XG blocks are documented in their own chapters. The XG part is
  shared in `common/xg/` through `profile-cs2x.typ`; the GS part is shared in `common/gs/` through
  `profile-cs2x.typ`.
- The CS2x has no Voice mode: the PRE voices are selected only inside the 3 fields of a Performance
  Layer. The Performance tables give real Bank Select and Program Change messages; the Layer voice
  tables give the internal Layer bytes `Voice Bank Number MSB`, `Voice Bank Number LSB` and
  `Voice Number`.
- The CS2x has 256 Preset Performances and 256 User Performances in 2 banks of 128. User Bank 1 uses
  address high bytes `70` to `74`, User Bank 2 uses `78` to `7C`.
- Use *GS* everywhere for the CS2x GS mode; the name *TG300B* appears only in the Overview as the
  Yamaha documentation name.
  address high bytes `70` to `74`, User Bank 2 uses `78` to `7C`.
- The CS2x System defaults are the values read back from the instrument (reserved bytes `40`, `01`,
  `00`, `01`; Sound Module Mode `03`; controller defaults `01`, `10`, `0B`, `49`, `50`, `48`, `11`,
  `51`, `4A`, `47`, `12`, `40`), not the conflicting Data List ranges.
- CS2x native block sizes: System `1A`, Current Performance Common `34`, FX `17` at offset `40`, CC
  `09` at offset `60`, Layer `2D`; User Common `34`, FX `15`, CC `09`, Layer `2D`. The FX and CC
  blocks sit at offsets `40` and `60`, not `30` and `50` as on the CS1x.
- Selecting XG mode through CS2x System `50 00 06` = `01` initializes XG Multi Part data; the
  caution chapter records the hardware observation.
- The CS1x compatibility model ID `4B` is receive only and accepts Current/User Performance data,
  not CS1x System data; all CS2x replies use model ID `63`.
- The Arpeggiator Type range is `00` to `27` (40 types); the Data List prints `00` to `17` in error.
- The Current and User Performance Common CC blocks print different ranges for the Portamento
  Switch; each block is described as printed.
- `cs2x-front.png` is a cutout of the thumbnail of the YouTube video "Yamaha - CS2X - DEMO (1999)"
  (`https://www.youtube.com/watch?v=HR61yREY-PM`, Bliter Underground); `cs2x-mainboard.jpg` is an
  enhanced crop of a frame of the YouTube video "Synthesizer Maintenance and Repair : Change the
  CS1x / CS2X / AN1x System Battery" (`https://www.youtube.com/watch?v=8sCOtUDE64s`, Cap10NRG
  Music); `cs1x-front.jpg` comes from the CS1x book (Audiofanzine).
