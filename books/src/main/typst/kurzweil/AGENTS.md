# Inside V.A.S.T Data model (Kurzweil K2600)

Blue book of `books/`, text in English, PDF `kurzweil-sysex-guide.pdf`. This file does not repeat what
`books/AGENTS.md` says (layout, theme, artwork, compilation): it only describes what is specific to
this book.

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=kurzweil" package
```

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, `include` of the parts |
| `part1.typ` | Part I: `part` and Overview chapter, then `include` of the following chapters |
| `part1-hardware.typ` | Chapter 2: The hardware (68340, Hobbes, Lisa, ROM, sample RAM) |
| `part1-pram-format.typ` | Chapter 3: PRAM Format |
| `part1-midi-format.typ` | Chapter 4: MIDI Format (hand-written "retrieving" tables), `include` of the memory map |
| `part1-memory_map.typ` | `===` section of MIDI Format, **generated**: memory mapping table |
| `part1-objects.typ` | Chapter 5: Objects, details of the objects |
| `part1-soundblocks.typ` | Chapter 6: SOUND_BLOCK, SFH, expansion envelopes |
| `part1-setups.typ` | Chapter 7: SETUP_2, zones, switchb/controlb, fxrtb |
| `part1-kdfx.typ` | Chapter 8: STUDIO, KDFX_PRESET, KDFX_ALG |
| `part1-triple.typ` | Chapter 9: Triple Modular Processing |
| `part2.typ` | Part II: API (Overview, Data model, Deserializers, Converter) |
| `part3-history.typ` | Part III: Archaeology / History |
| `kurzweil-model.svg` | Model diagram, at the root of the book |
| `assets/` | Screenshots and board pictures of the chapters |
| `scripts/` | Generators and patches for `part1-memory_map.typ` |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The K2600 format | 1 Overview, 2 The hardware, 3 PRAM Format, 4 MIDI Format, 5 Objects, 6 Sound blocks, 7 Setups, 8 KDFX, 9 Triple |
| II. API | 1 Overview, 2 Data model, 3 Deserializers, 4 Converter |
| III. Archaeology | 1 History |

## Division between MIDI Format, PRAM Format and Objects

Part I separates 3 levels, and content never goes in the wrong chapter:

- `part1-midi-format.typ`: only what concerns the MIDI transport (frame, commands, wire encodings,
  message sizes, behaviour of the `DUMP`, `READ` and `WRITE` commands).
- `part1-pram-format.typ`: only what concerns the PRAM container (file header, blocks, alignment,
  samples).
- `part1-objects.typ`: the internal model of the synthesizer, independent of the encoding: object
  types, segments, fields, format versions, keymaps, master block. Those objects are then encoded
  either in MIDI or in PRAM.

A field or an object structure (for example `fmt`, `PGM_COMMON`, `LAYER`) goes in Objects. A rule
specific to the command that transports the object goes in MIDI Format. A rule specific to the file
goes in PRAM Format.

## `part1-memory_map.typ` is generated

The file is never edited by hand: it is rewritten by `scripts/generate.ps1`, which reads the HTML of
the scan session and produces the table.

```powershell
cd books/src/main/typst/kurzweil
powershell -File scripts\generate.ps1
```

- Source: `Manuals/Kurzweil/kurzweil-scan/kurzweil-object-types.html` (local directory, not
  versioned). Without that file, the table cannot be regenerated: the `.typ` already produced remains
  the reference.
- `scripts/get_types.ps1` lists the object types found in the HTML.
- `scripts/fix_ids.ps1`, `fix_responses.ps1` and `add_bank_column.ps1` are one-off patches applied
  after the generator: they fix IDs and response sizes, and add the Bank column.

## Vocabulary

- The *edit buffer* is the copy in RAM that the synthesizer plays (`0x05000000`); a *user preset* is a
  patch stored in flash memory.

## Specifics

- The book has no `lib.typ`: its tables are plain `table`s with a grey header, inside a `figure`,
  like those of the other books.
- `theme` overrides only `main` (`rgb("#19a3f3")`): the cover band, the chapter titles and the header
  keep the values from `default-theme`.
- `init` passes `part-style: 0` and `outline-depth: 4`, with the labels `Chapter`, `Part` and
  "List of Figures" / "List of Tables".
- The MIDI Format chapter is the largest file of the book (82 KB): its tables are written by hand,
  one per message type, and do not come from the HTML.
