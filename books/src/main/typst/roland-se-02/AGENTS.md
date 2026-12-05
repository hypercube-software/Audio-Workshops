# Roland SE-02 Sysex format

Red book of `books/`, in `roland-se-02/`, text in English, PDF `roland-se02-sysex-guide.pdf`. This
file does not repeat what `books/AGENTS.md` says (layout, theme, artwork, compilation): it only
describes what is specific to this book.

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=roland-se-02" package
```

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `kfigure`, `cref`, `caveat`, `song-part`, `pattern-step`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the addresses, the memory map, the official editor, the factory restore |
| `part1-hardware.typ` | Chapter 2: the 2 boards, the Cortex-M, the analog voice, the flash memory |
| `part1-sysex.typ` | Chapter 3: the frame, `RQ1`, `DT1`, the size field, the device inquiry, the checksum |
| `part2-encodings.typ` | Chapter 3: the parameter encodings |
| `part2-system.typ` | Part II, chapter 1: the system settings |
| `part3-patch-block.typ` | Part III, chapter 1: the patch block |
| `part3-patch-params.typ` | Chapter 2: the patch parameters |
| `part4-seq-params.typ` | Part IV, chapter 1: the sequencer parameters |
| `part4-seq-patterns.typ` | Chapter 2: the patterns |
| `part4-seq-songs.typ` | Chapter 3: the songs |
| `assets/` | Screenshots and PCB pictures of the chapters |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The SE-02 protocol | 1 Overview, 2 The hardware, 3 SysEx messages, 4 Encodings |
| II. Global settings | 1 System settings |
| III. Synth engine | 1 The patch block, 2 Patch parameters |
| IV. Sequencer | 1 Sequencer parameters, 2 Patterns, 3 Songs |

## Helpers of `lib.typ`

| Helper | Usage |
|--------|-------|
| `ptable(..)` | Parameter table, 8.5pt body, grey header. Same arguments as `table` |
| `head(..)` | Header row of a `ptable` |
| `kfigure(..)` | Unbreakable, centred `figure`: the caption stays with the table |
| `cref(<label>)` | Cross-reference to a chapter of another part: prints "Part III, chapter 1", remains clickable |
| `caveat(body)` | Warning box (book's red rule) |
| `addr(a)` | An address in the SE-02 space, in code font |
| `val(v, hex: ..)` | A parameter value, with its hexadecimal form when it helps |
| `song-part(payload)` | A song part as 8 coloured bytes, `"04 0A 02 5C 07 00 00 00"` |
| `pattern-step(payload)` | A pattern step as 8 coloured bytes, `"01 24 54 00 00 19 06 0D"` |

## Rules specific to this book

- 8-byte blocks are drawn with `song-part` or `pattern-step`, never by hand: their colours group the
  fields (pattern, bank, patch, repeats, reserved; note switch, note number, gate, glide, PRM switch,
  parameter ID, value).
- The device ID is fixed at `0x10`: every frame carries it, whatever the MIDI channel.
- An address is 4 bytes of 7 bits, most significant group first, and gives a 28-bit space.
- The checksum is computed over the address and the payload: sum of the bytes modulo `0x7F`, then
  negation.
