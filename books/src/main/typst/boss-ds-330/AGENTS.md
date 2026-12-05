# Boss DS-330 Sysex format

Purple book of `books/`, in `boss-ds-330/`, text in English, PDF `boss-ds-330-sysex-guide.pdf`. This
file does not repeat what `books/AGENTS.md` says (layout, theme, artwork, compilation): it only
describes what is specific to this book.

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=boss-ds-330" package
```

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `caveat`, `addr`, `val`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the addresses, the memory map, the 30 variations |
| `part1-hardware.typ` | Chapter 2: the H8/500, the tone generator, the 256 KiB ROM |
| `part1-sysex.typ` | Chapter 3: the frame, `RQ1`, `DT1`, the checksum |
| `part1-encodings.typ` | Chapter 4: the 2 encodings, `BYTES` and `NIBBLES` |
| `part2-system.typ` | Part II, chapter 1: the system settings |
| `part3-patch-common.typ` | Part III, chapter 1: the common patch parameters (name, reverb, chorus) |
| `part3-patch-params.typ` | Chapter 2: the parameters of the 16 parts |
| `part3-patch-sends.typ` | Chapter 3: the sends of the 16 parts |
| `part4-drum-maps.typ` | Part IV, chapter 1: the 2 drum maps |
| `part4-bulk-dump.typ` | Chapter 2: the bulk dump in `NIBBLES` |
| `assets/` | Screenshots and PCB pictures of the chapters |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The DS-330 protocol | 1 Overview, 2 The hardware, 3 SysEx messages, 4 Encodings |
| II. System area | 1 System settings |
| III. Patch area | 1 Patch common, 2 Patch parameters, 3 Patch sends |
| IV. Drum maps and bulk dump | 1 Drum maps, 2 The bulk dump |

## Rules specific to this book

- The DS-330 is a *Roland Sound Canvas* (SC-55) rebadged by Boss. Two modes coexist: the *multi* mode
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
