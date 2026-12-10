# E-mu Morpheus & UltraProteus Sysex Format Reference

Indigo book of `books/`, id `emu-morpheus`, text in English, PDF
`emu-morpheus-ultraproteus-sysex-guide.pdf`.

## Specificity: 2 machines, 1 dialect

The Morpheus (1993) and the UltraProteus (1994) are 2 rack modules of E-mu Systems built on the same
Z-plane synthesis. They answer the same message, with the same device ID, the same 278-word preset,
the same checksum and the same modulation language: a message written for one is read by the other.
The book describes the protocol once and marks the points where the machines differ.

The differences are counted, not assumed: the sample ROM (8 MB against 16 MB), the 242 and 470
waveforms, the 197 and 288 Z-plane filters. Part IV measures the overlap of the 2 ROMs and gives the
correspondence.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, indigo theme, `include` of the parts |
| `lib.typ` | Chapter helpers of the book |
| `part1-overview.typ` | Part I, chapter 1: the 2 machines, the preset model, the editor, the conventions |
| `part1-history.typ` | Chapter 2: Rossum, the samplers, the Z-plane filter |
| `part1-hardware.typ` | Chapter 3: the 68020, the 2 ROMs, the Z-plane filter, the panels |
| `part1-frames.typ` | Chapter 4: the message, the device ID, the product ID, the commands |
| `part1-encodings.typ` | Chapter 5: the 14-bit words, the names, the checksum |
| `part2-layout.typ` | Part II, chapter 1: the 278 words of a preset |
| `part2-layers.typ` | Chapter 2: the 2 layers of 35 words and their filter |
| `part2-modulation.typ` | Chapter 3: patchcords, LFOs, function generators, Aux Env |
| `part2-waves.typ` | Chapter 4: the 242 Morpheus and 470 UltraProteus waveforms |
| `part2-filters.typ` | Chapter 5: the 197 and 288 Z-plane filters |
| `part2-hyperpreset.typ` | Chapter 6: the 237 words of a hyperpreset and its 16 zones |
| `part2-editing.typ` | Chapter 7: the 02/03 parameter path, the edit buffer, Compare Mode |
| `part3-banks.typ` | Part III, chapter 1: the 5 banks, CC32 and program change |
| `part3-midimap.typ` | Chapter 2: the 360 words of a midimap, the 16 channels, FX A/B |
| `part3-globals.typ` | Chapter 3: the global parameters 256 to 326 |
| `part3-maps.typ` | Chapter 4: the 4 program maps and the tuning table |
| `part3-lists.typ` | Chapter 5: the `0E`, `56`, `12`, `50`, `52`, `54`, `0A` and `0C` requests |
| `part4-shared.typ` | Part IV, chapter 1: what a Morpheus preset and an UltraProteus share |
| `part4-mapping.typ` | Chapter 2: the 242-waveform correspondence, table included |
| `part4-converting.typ` | Chapter 3: converting a bank, delivering it, checking it |
| `part5-examples.typ` | Part V, chapter 1: complete messages for the common operations |
| `assets/` | Pictures used by the chapters |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The two machines | 1 Overview, 2 A short history, 3 The hardware, 4 MIDI Protocol, 5 Value encodings |
| II. The preset | 1 Preset layout, 2 The 2 layers, 3 Modulation, 4 The waveforms, 5 The Z-plane filters, 6 Hyperpresets, 7 Editing with parameters |
| III. Banks, midimaps and settings | 1 Banks and program change, 2 Midimaps, 3 Global settings, 4 Program maps and tuning, 5 Lists, version and configuration |
| IV. From the Morpheus to the UltraProteus | 1 What the 2 machines share, 2 The waveform correspondence, 3 Converting a bank |
| V. Examples | 1 Common operations |

Chapter 1 of part I establishes the preset model; the following chapters refer to it.

## Vocabulary

- *preset*: a complete sound, 278 words, 1 layer pair and its modulation.
- *layer*: 1 of the 2 layers of a preset, 35 words each, with its own filter.
- *hyperpreset*: a preset of 16 zones, 237 words, each zone pointing to a preset.
- *midimap*: the map of the 16 channels, 360 words, with the FX A/B assignment.
- *bank*: a set of presets, selected by CC32 and a program change.
- *Z-plane filter*: a space of responses, moved by the morph control, not a filter chosen from a list.
- *product ID*: `0C` for both machines.
- *14-bit word*: the unit of the payload, carried by 2 MIDI bytes.

## Rules specific to this book

- The book describes the shared protocol once. A sentence on a difference names both machines.
- The waveform and filter counts are `242`/`197` for the Morpheus and `470`/`288` for the
  UltraProteus; no other pair of numbers is used.
- The waveform correspondence of part IV is measured; it never extrapolates from a name.
- The 2 front panels are shown together in the Overview; a chapter does not repeat a machine photo.
