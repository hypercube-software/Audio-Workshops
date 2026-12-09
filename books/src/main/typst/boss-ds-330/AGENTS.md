# Boss DS-330 Sysex format

Purple book of `books/`, id `boss-ds-330`, text in English, PDF `boss-ds-330-sysex-guide.pdf`.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `caveat`, `addr`, `val`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the addresses, the memory map, the 30 variations |
| `part1-history.typ` | Part I, chapter 2: the MT-32, Kakehashi, General MIDI, GS and XG, the DS-330, the Windows synth, Bobby Prince |
| `part1-hardware.typ` | Chapter 3: the H8/500, the tone generator, the 256 KiB ROM |
| `part1-sysex.typ` | Chapter 4: the frame, `RQ1`, `DT1`, the checksum |
| `part1-encodings.typ` | Chapter 5: the 2 encodings, `BYTES` and `NIBBLES` |
| `part2-system.typ` | Part II, chapter 1: the system settings |
| `part3-patch-common.typ` | Part III, chapter 1: the common patch parameters (name, reverb, chorus) |
| `part3-patch-params.typ` | Chapter 2: the parameters of the 16 parts |
| `part3-patch-sends.typ` | Chapter 3: the sends of the 16 parts |
| `part4-drum-maps.typ` | Part IV, chapter 1: the 2 drum maps |
| `part4-bulk-dump.typ` | Chapter 2: the bulk dump in `NIBBLES` |
| `assets/` | Screenshots, PCB pictures, and the MT-32 of the history chapter |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The DS-330 protocol | 1 Overview, 2 A short history, 3 The hardware, 4 SysEx messages, 5 Encodings |
| II. System area | 1 System settings |
| III. Patch area | 1 Patch common, 2 Patch parameters, 3 Patch sends |
| IV. Drum maps and bulk dump | 1 Drum maps, 2 The bulk dump |

## Rules specific to this book

- The DS-330 is a *Roland Sound Canvas* rebadged by Boss: the SC-33, with fewer tones (156 against 226). Two modes coexist: the *multi* mode
  (GS), model ID `0x42` shared by all Sound Canvas devices, and the *single* mode, model ID `0x55`.
  The single mode is *write-only* (an `RQ1` to its areas receives no answer; it is read with a dump,
  written with a `DT1`). There is no device inquiry specific to the DS-330.
- An address is 3 bytes of 7 bits, most significant group first: a 21-bit space. The device ID is
  configurable from `0x00` to `0x1F` (*Device ID Number* setting 1 to 32, factory default 17, i.e.
  `0x10`). The model ID fits in 1 byte.
- The checksum is computed over the address and the payload: sum of the bytes modulo `0x7F`, then
  negation. The classic Roland rule.
- Two encodings coexist: `BYTES` (normal areas) and `NIBBLES` (the bulk dump). The encodings chapter
  is the reference for the 2 forms.
- The 16 part blocks are in a specific order: block 0 is the drum part (channel 10, stored as `09`),
  blocks 1 to 9 are channels 1 to 9, and blocks A to F are channels 11 to 16. The channel is stored
  *minus 1*. Never present the order as "block 0 = channel 1" or as "block n = channel n for every n".
