# Roland SE-02 Sysex format

Red book of `books/`, id `roland-se-02`, text in English, PDF `roland-se02-sysex-guide.pdf`.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `kfigure`, `cref`, `caveat`, `song-part`, `pattern-step`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the addresses, the memory map, the official editor, the factory restore |
| `part1-history.typ` | Chapter 2: the Boutique line, Studio Electronics, the SE-1, the SE-02 |
| `part1-hardware.typ` | Chapter 3: the 2 boards, the Cortex-M, the analog voice, the flash memory |
| `part1-sysex.typ` | Chapter 4: the frame, `RQ1`, `DT1`, the size field, the device inquiry, the checksum |
| `part2-encodings.typ` | Chapter 5: the parameter encodings |
| `part2-system.typ` | Part II, chapter 1: the system settings |
| `part3-patch-block.typ` | Part III, chapter 1: the patch block |
| `part3-patch-params.typ` | Chapter 2: the patch parameters |
| `part4-seq-params.typ` | Part IV, chapter 1: the sequencer parameters |
| `part4-seq-patterns.typ` | Chapter 2: the patterns |
| `part4-seq-songs.typ` | Chapter 3: the songs |
| `assets/` | Photographs: the SE-02 in Overview, the SE-1 in History, the 2 boards in Hardware, and the PCB close-ups of the chapters |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The SE-02 protocol | 1 Overview, 2 A short history, 3 The hardware, 4 SysEx messages, 5 Encodings |
| II. Global settings | 1 System settings |
| III. Synth engine | 1 The patch block, 2 Patch parameters |
| IV. Sequencer | 1 Sequencer parameters, 2 Patterns, 3 Songs |

## Rules specific to this book

- 8-byte blocks are drawn with `song-part` or `pattern-step`, never by hand: their colours group the
  fields (pattern, bank, patch, repeats, reserved; note switch, note number, gate, glide, PRM switch,
  parameter ID, value).
- The device ID is fixed at `0x10`: every frame carries it, whatever the MIDI channel.
- An address is 4 bytes of 7 bits, most significant group first, and gives a 28-bit space.
- The checksum is computed over the address and the payload: sum of the bytes modulo `0x7F`, then
  negation.
