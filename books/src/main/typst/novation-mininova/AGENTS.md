# Novation MiniNova Sysex Format Reference

Ocean book of `books/`, id `novation-mininova`, text in English, PDF
`novation-mininova-sysex-guide.pdf`.

## Specificity

Novation publishes the *MiniNova User Manual*, the *MiniNova Editor User Guide*,
the *MIDI implementation* chart and the *Extended CC & NRPN* chart, version 0002. The
book restates those documents and adds the SysEx message format, the 512-byte patch block, the
global settings block, the checksums, the metadata, the device status and the update
container.

The complete Control Change table (108 entries) and the complete NRPN table (382
entries, split into category sections tinted by category colour) are in Part IV,
chapter 1. Every entry of the official
chart appears once. The patch map in Part II covers the 540 entries of the 512-byte
block.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, ocean theme `#1A7FA8`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the sources, the scope, the conventions |
| `part1-history.typ` | Part I, chapter 2: Novation, Chris Huggett, the Nova line and the MiniNova |
| `part1-hardware.typ` | Chapter 3: the synth engine, the STM32, the memory and the connectors |
| `part1-frames.typ` | Chapter 4: the message, the commands, the firmware commands, the version query |
| `part1-encodings.typ` | Chapter 5: the 7-bit bytes, the 14-bit values, the 32-bit checksum split, the update packing |
| `part2-layout.typ` | Part II, chapter 1: the 512-byte block, the regions, the header and the voice block |
| `part2-oscillators.typ` | Chapter 2: oscillators 1 to 3, mixer, noise and FX levels |
| `part2-filter-envelopes.typ` | Chapter 3: filter routing, filters 1 and 2, pan and the 6 envelopes |
| `part2-lfos.typ` | Chapter 4: LFO 1 to 3 and their flags |
| `part2-effects.typ` | Chapter 5: routing, 5 slots, EQ, compressors, distortion, delay, reverb, chorus |
| `part2-gator.typ` | Chapter 6: the Gator controls and the 32 step levels |
| `part2-vocoder.typ` | Chapter 7: vocoder, chorder, VocalTune and the spectrum levels |
| `part2-arp.typ` | Chapter 8: arpeggiator and clock |
| `part2-modulation.typ` | Chapter 9: the 20 modulation matrix slots |
| `part2-tweaks.typ` | Chapter 10: the animate bits and the 8 Tweak slots |
| `part3-settings.typ` | Part III, chapter 1: the 32-byte global settings block |
| `part3-metadata-status.typ` | Chapter 2: patch metadata, device status and panel control |
| `part3-checksums-banks.typ` | Chapter 3: per-patch checksum, bank checksum and bank operations |
| `part4-remote.typ` | Part IV, chapter 1: the complete CC and NRPN tables |
| `part4-enumerations.typ` | Chapter 2: waveforms, LFO shapes, sources, destinations and value tables |
| `part4-examples.typ` | Chapter 3: complete messages for the common operations |
| `part4-update.typ` | Chapter 4: the firmware update container and the version query |
| `assets/` | MiniNova in Overview; SuperNova, SuperNova II, Nova, UltraNova and Chris Huggett in History |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The MiniNova protocol | 1 Overview, 2 A short history, 3 The hardware, 4 MIDI Protocol, 5 Value encodings |
| II. The Single patch | 1 Patch block layout, 2 Oscillators and mixer, 3 Filters, pan and envelopes, 4 LFOs, 5 Effects, 6 Gator, 7 Vocoder, Chorder and VocalTune, 8 Arpeggiator and clock, 9 Modulation matrix, 10 Tweaks and animate |
| III. Global settings and system messages | 1 Global settings, 2 Patch metadata, status and panel control, 3 Checksums and banks |
| IV. Remote control and firmware | 1 CC and NRPN, 2 Enumerations, 3 SysEx examples, 4 Firmware update |

Chapter 1 of part II establishes the 512-byte block model; the following chapters refer
to it and do not explain it again.

## Vocabulary

- *Single patch*: the working or stored sound, a 512-byte block inside a 526-byte message, 3 banks of 128 slots.
- *edit buffer*: the working patch in RAM; the patch block starts with the prefix `00 2A`.
- *slot*: a bank location, addressed by a bank `01` to `03` and a program `00` to `7F`.
- *settings*: the 32-byte global block inside a 46-byte message.
- *patch metadata*: the 33-byte message with name, category, genre and Chorder Transpose.
- *message offset*: an offset from the `F0` of the message; *block offset*: an offset from
  the start of the 512-byte block (message offset minus `0x0D`).
- *command field*: the 2 bytes at offsets `0x07` and `0x08`; the high byte is the command
  *code*, the low byte is the *subcode* (type and flags). The 4 argument bytes `a0` to
  `a3` follow at `0x09` to `0x0C`. The firmware commands instead have a 5-byte header and
  a 1-byte selector at `0x05`.
- *command name*: `SEND_PATCH`, `SEND_PATCH_CHECKSUM`, `STORE_PATCH`,
  `STORE_PATCH_CHECKSUM`, `SEND_SETTINGS`, `GET_PATCH`, `GET_PATCH_CHECKSUM`,
  `GET_STORED_PATCH`, `GET_STORED_PATCH_CHECKSUM`, `GET_SETTINGS`, `GET_BANK`,
  `GET_STATUS`, `GET_METADATA`, `SEND_METADATA`, `SET_PANEL`, `GET_VERSION`,
  `UPDATE_HEADER`, `UPDATE_DATA`, `UPDATE_FINAL`, `UPLOAD_TABLE`.
- *Tweak*: the 8 patch parameters controlled by the performance knobs.
- *Animate*: the 8 modifications stored in the patch.

## Rules specific to this book

- A command is identified by its code and the Chk bit of the subcode: `SEND_PATCH` is
  `00` with Chk 0 and `SEND_PATCH_CHECKSUM` is `00` with Chk 1; the same rule applies to
  `STORE_*` and `GET_*`. Never describe `SEND_PATCH` as having 2 forms.
- The firmware commands use the header `F0 00 20 29 00` and a 1-byte selector at `0x05`.
  They are dangerous and reserved for firmware updates. Never call them an
  "update namespace": `UPDATE_HEADER` arms the update flag and resets into the bootloader;
  `UPDATE_DATA` and `UPDATE_FINAL` require the bootloader update mode; `GET_VERSION` and
  `UPLOAD_TABLE` are handled by the application.
- Part II parameter tables give both the block offset and the message offset. For a
  message offset, add `0x0D` to the block offset.
- The patch map follows the official editor XML for the Filter2 fields at block
  `0x57` to `0x5B` and corrects the label of Envelope 6 Delay and the decay slopes.
- The tempo controller `2:63` is emitted by the instrument and ignored on reception; the
  working method is the patch block pair at `0x1B2`/`0x1B3`.
- The complete CC table sorts by controller number and has no Size column, because a CC
  value is always 1 byte. The complete NRPN table is split into one section per category
  colour (Envelopes, LFOs, Effects routing, …); a section title names the category, while
  the NRPN MSB appears only in the NRPN column. Rows are sorted by NRPN address inside each
  section, and each row is tinted with its category colour (`row-fill` in `lib.typ`). Its
  Size column gives the value width in MIDI bytes: `1` for a 7-bit value on `CC 6`, `2` for
  a 14-bit value on `CC 6` and `CC 38` (`2:63` Tempo Rate and `4:0` to `4:7` Tweak
  assignments).
- The ocean theme uses `#1A7FA8` as accent and its own seed (`themes.ocean.seed: 641`);
  do not reuse a seed from another book.
