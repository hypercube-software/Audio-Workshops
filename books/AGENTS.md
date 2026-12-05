# Books

Typst documentation for the instruments supported by Audio-Workshops.
One book = one sub-directory of `books/src/main/typst` whose entry point is always `main.typ`.
The final PDF name is not imposed by the directory: it is declared in
`books/config/books/<book>.yaml` (key `pdf`, for example `kurzweil-sysex-guide.pdf`).

This file contains only what the 9 books share. Each book can have its own `AGENTS.md`, next to its
`main.typ`: it lists its files, its Typst helpers and its own writing rules. The writing rules
shared by the whole repository are in the root `AGENTS.md`; they apply to the 9 books.

## Where to write a rule

- A rule that applies to several books goes in this file, `books/AGENTS.md`.
- A rule that applies to only one book goes in its `AGENTS.md`, next to its `main.typ`.
- A shared rule is never copied into a book's `AGENTS.md`: 2 copies make 2 sources of truth, and the
  next change will forget one.
- Rules that concern the whole repository, outside the books, stay in the root `AGENTS.md`.

## Per-book AGENTS.md

Each book may have an `AGENTS.md` next to its `main.typ`. It contains only what is specific to that
book:

- its theme, directory, `books.only` id and PDF name in the first paragraph;
- its file list;
- its parts and chapters;
- its vocabulary;
- its own writing rules and specific sections.

Shared rules (configuration, theme, artwork, helpers, tables, captions, compilation) live in this
file and are never copied into a book file. A book file does not repeat the build command: the only
parameter is its id, the name of `config/books/<id>.yaml`:

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=<id>" package
```

When a book repeats its file list in the header comment of `main.typ`, keep the 2 lists in sync.

## The 9 books

| Book | Directory | Theme | Id `books.only` | PDF |
|------|-----------|-------|-----------------|-----|
| Inside V.A.S.T Data model (K2600) | `kurzweil/` | blue | `kurzweil` | `kurzweil-sysex-guide.pdf` |
| Roland SE-02 Sysex format | `roland-se-02/` | red | `roland-se-02` | `roland-se02-sysex-guide.pdf` |
| AKAI MPK-261 Sysex and Memory Reference | `akai-mpk261/` | green | `akai-mpk261` | `akai-mpk-261-sysex-guide.pdf` |
| Boss DS-330 Sysex format | `boss-ds-330/` | purple | `boss-ds-330` | `boss-ds-330-sysex-guide.pdf` |
| Novation Summit Sysex Format Reference | `novation-summit/` | azure | `novation-summit` | `novation-summit-sysex-guide.pdf` |
| Evolution EVS-1 Sysex Format Reference | `evolution-evs1/` | amber | `evolution-evs1` | `evolution-evs1-sysex-guide.pdf` |
| E-mu Morpheus & UltraProteus Sysex Format Reference | `emu-morpheus/` | indigo | `emu-morpheus` | `emu-morpheus-ultraproteus-sysex-guide.pdf` |
| Ensoniq VFX Sysex Format Reference | `ensoniq-vfx/` | teal | `ensoniq-vfx` | `ensoniq-vfx-sysex-guide.pdf` |
| M-Audio Venom Sysex Format Reference | `m-audio-venom/` | orange | `m-audio-venom` | `m-audio-venom-sysex-guide.pdf` |

## Structure

```
books/
  config/                        # Build configuration
    themes.yaml                  # Seeds, colours and names of the themes
    books/<book>.yaml            # Root, entry, theme, PDF, cover, metadata
  src/main/typst/                # Typst project root (pass it with --root)
    common/                      # Shared by all books
      settings.typ               # init(), theme, colours, helpers, copyright
      template/                  # Book template (lib.typ, outline, index, theorems, fonts)
      assets/                    # Shared artwork (generated)
        generated/<theme>/       # cover.svg, part.svg, banner-hexagon.svg, banner-wave.svg, banner-bands.svg
      sample.bib
    kurzweil/                    # One book: its chapters, assets, AGENTS.md
    roland-se-02/
    akai-mpk261/
    boss-ds-330/
    novation-summit/
    evolution-evs1/
    emu-morpheus/
    ensoniq-vfx/
    m-audio-venom/
    playground/                  # Sandbox (not versioned)
```

The shared artwork is generated in `common/assets/generated/` (sub-directories `blue/`, `red/`,
`green/`, `purple/`, `azure/`, `amber/`, `indigo/`, `teal/`, `orange/`) by
`src/main/generator/GenerateSvgBackgrounds.java`, and exposed by `settings.typ` as `*-book-cover`,
`*-chapter-banner`, `*-outline-banner` and `*-bands-banner`.

## Book configuration

Each book has a YAML file in `books/config/books/`. The file name is the book id
(`kurzweil`, `roland-se-02`, `akai-mpk261`…), the value taken by `-Dbooks.only`. The file carries
everything the build and the Docsify site know about the book:

| Key            | Role                                                          |
|----------------|---------------------------------------------------------------|
| `title`        | Book name                                                     |
| `subtitle`     | Subtitle (optional)                                           |
| `brand`        | Synthesizer brand                                             |
| `models`       | YAML list of models                                           |
| `description`  | Book presentation, for Docsify (free text, multi-line)        |
| `theme`        | Artwork theme, defined in `config/themes.yaml`                |
| `device`       | Device name in the Docsify table (optional; default: brand + models) |
| `site-title`   | Book title in the Docsify table (optional; default: subtitle or title) |
| `root`         | Typst root, relative to `books/` (`src/main/typst`)           |
| `entry`        | Entry point, relative to `root` (`kurzweil/main.typ`)         |
| `pdf`          | PDF name produced in `books/target/`                          |
| `cover`        | Site cover JPEG path, relative to `books/`                    |

```yaml
title: AKAI MPK-261
brand: AKAI
models:
  - MPK-261
description: >-
  A 61-key MIDI controller of the AKAI MPK2 series, with 141 programmable
  controls and 30 presets. AKAI never published the memory format of the unit,
  so this book documents it from the device itself.
theme: green
root: src/main/typst
entry: akai-mpk261/main.typ
pdf: akai-mpk-261-sysex-guide.pdf
cover: ../site/docs/assets/akai-mpk-261-sysex-guide-cover.jpg
```

The `>-` block folds the description onto one logical line; `|` keeps the line breaks. Paths are
relative to the `books/` module, never to the current directory: the build works from the repository
root as well as from `books/`. Adding a book = adding a file here and a directory under
`src/main/typst/`, without touching the POM.

## Docsify books page

`src/main/generator/GenerateDocsifyBooksPage.java` reads `config/books/*.yaml` and rewrites 2 things
in `site/docs/midi-sysex.md`:

- the block between `<!-- BEGIN BOOKS TABLE -->` and `<!-- END BOOKS TABLE -->`;
- every `<book-card>...</book-card>` element, matched by its `pdf` attribute.

It runs at `generate-resources`, right after the books are compiled. The table columns are Cover,
Manufacturer, Device, Title, Description and Download; rows are sorted by brand, then device. A card
title is `title`, an em dash, `subtitle` and a final period. Never edit the block or the cards by
hand: change the book YAML and rebuild.

The optional `device` and `site-title` keys override the generated labels when the brand/model pair
is not the name shown on the site.

## Book settings

Each entry point imports `common/settings.typ` and then calls `init`, overriding only what differs.
Keys of `theme` that are not provided take their value from `default-theme` (defined in
`common/settings.typ`).

| `theme` key          | Default              | Role                                          |
|----------------------|----------------------|-----------------------------------------------|
| `main`               | `rgb("#19a3f3")`     | Accent colour (links, numbers, parts)         |
| `cover-background`   | `auto`               | Title band of the cover page (`auto` = `main` lightened at 70%) |
| `heading-background` | `rgb("#FFFFFFAA")`   | Chapter title band                            |
| `header-background`  | `none`               | Running page header background (`none` = transparent) |

The artwork comes from the theme declared in `config/books/<book>.yaml`: `CompileTypstBooks` passes
`--input book-theme=<id>` to Typst, and `init` derives the cover, the part backgrounds and the 3
banners from it through `theme-artwork`. Each `main.typ` keeps the same id as a default, so a direct
`typst compile` works without `--input`.

Chapter banners alternate automatically: `chapter("Title")` without `image:` takes the next banner
from the theme, chosen by the chapter number. The `banner-cycle` counter is never reset by `part`, so
the alternation continues from one part to the next.

Other useful arguments of `init`: `cover:`, `part-background:`, `banners:`, `image-index:` (explicit
overrides, ignored when `theme-name` is provided), `copyright:` (`copyright-notice(edition: "..")`),
`part-style:`, `outline-depth:`.

```typ
#import "../common/settings.typ": *

#let book-theme = sys.inputs.at("book-theme", default: "red")

#show: init.with(
  title: "My book",
  theme-name: book-theme,
  theme: (
    main: rgb("#c8102e"),
    heading-background: rgb("#c8102e").lighten(84%),
    header-background: rgb("#c8102e").lighten(90%),
  ),
)
#chapter("Overview") // hexagons, then waves, then bands, then hexagons again
#include "part1.typ"
```

A book without artwork passes `theme-name: none, cover: none, image-index: none`: the banners are
then painted with the theme colours.

## Typst helpers

The books with a `lib.typ` share these helpers. The last rows name the books that provide the extra
helpers; a book file does not repeat this table.

| Helper | Usage |
|--------|-------|
| `ptable(..)` | Parameter table, 8.5pt body, grey header. Same arguments as `table` |
| `head(..)` | Header row of a `ptable` |
| `kfigure(..)` | Unbreakable `figure`: the caption stays with the table. For small tables |
| `cref(<label>)` | Cross-reference to a chapter of another part: prints "Part III, chapter 1", remains clickable |
| `caveat(body)` | Warning box for an unestablished point, or for a write that damages the memory |
| `frame(figure, ..fields)` | Bytefield with its colour legend (`evolution-evs1`, `novation-summit`) |
| `addr(a)` | An address in the book's space, in code font (`roland-se-02`, `boss-ds-330`) |
| `val(v, hex: ..)` | A parameter value, with its hexadecimal form when it helps (`roland-se-02`, `boss-ds-330`) |
| `song-part(payload)` | A song part as 8 coloured bytes (`roland-se-02`) |
| `pattern-step(payload)` | A pattern step as 8 coloured bytes (`roland-se-02`) |

## Generated artwork

`src/main/generator/GenerateSvgBackgrounds.java` reads `config/themes.yaml` and writes the SVG files
to `common/assets/generated/<theme>/` during the `initialize` phase of `books/pom.xml`: `cover.svg`
(A4 with the mesh), `part.svg` (A4, same gradient and glow as the cover but without the mesh),
`banner-hexagon.svg`, `banner-wave.svg` and `banner-bands.svg` (21 x 9.4 cm banners). The sizes match
the printed area, so nothing is stretched at render time.

One file drives all themes: `config/themes.yaml`.

| YAML key                                  | Role                                                          |
|-------------------------------------------|---------------------------------------------------------------|
| `seed`                                    | Common seed (2481). Same seed = same files, bit for bit       |
| `output`                                  | Output directory, relative to `books/`                        |
| `themes`                                  | Theme table, in file order                                    |
| `themes.<id>.name`                        | Human-readable theme name                                     |
| `themes.<id>.seed`                        | Theme seed offset: each book gets its own grid                |
| `themes.<id>.base`, `.deep`, `.line`      | Dark background colours                                       |
| `themes.<id>.accent`, `.spark`            | Mesh, curve and highlight colours                             |

The options remain Maven properties, with no effect on the content: `-Dsvg.debug=true` (black
background, red and blue grids) and `-Dsvg.force=true` (regenerate even when nothing changed).

```powershell
.\mvnw.cmd -f books\pom.xml initialize -Dsvg.debug=true
.\mvnw.cmd -f books\pom.xml initialize -Dsvg.force=true
```

The generator stores a fingerprint of the themes file, of the debug option and of its own source in
`generated/.stamp`. When it matches and the 5 files of every theme exist, nothing is rewritten: a
build with no change only pays the Java startup. Any change of colour, seed or generator triggers a
regeneration. `mvn clean` keeps the folder (it is a cache, it does not live in `target/`), and
`-Dsvg.force=true` forces the regeneration.

The geometry is produced by `java.util.Random` with a fixed seed and `StrictMath`, with `Locale.ROOT`
formatting and LF line endings: 2 successive builds produce identical files.

## Writing rules

These rules apply to the 9 books. They cover the published text: prose, titles, captions and table
cells.

### Prose and titles

- Numbers are written in digits, never in letters: `12-bit`, `2 nibbles`, `4 blocks`, `1 byte`,
  not `twelve-bit`, `two nibbles`. The rule applies to prose, titles, captions and table cells.
- Prefer bullet lists and short lines to a sentence that enumerates several things.
- Never carry 2 opposing concepts in 1 sentence or 1 paragraph (`RAM` and `flash memory`, `edit
  buffer` and `user preset`, `global settings` and `preset`). Each gets its own bullet, with the
  concept in italics at the start (`- *RAM* holds the settings the unit works with.` then `- *Flash
  memory* holds the saved settings.`). When the pair needs more than a bullet, each gets its own
  section. The 2 lists read faster than the compact paragraph, and the name at the start of the
  bullet catches the eye when the reader scans the page.
- Describe, do not oppose: say where a thing lives and what it contains. Avoid sentences of the form
  "A does not change B" or "A has no effect on C": they multiply endlessly.
  Distinguish 2 negations. *Factual negation* states an impossibility or a real absence in the
  protocol ("the frame carries no checksum", "device ID `0x7F` is not a channel"): it is allowed.
  *Stylistic negation* describes the device by what it does not do, or by what is not found in a
  place ("it does not change the sound", "you will not find the tempo here"): it is forbidden. A
  spec, a spreadsheet or a reverse engineering report often uses the second; rewrite it as a
  positive description of what the device does or contains.
- Never judge: no "this is confusing", "this is ugly", "unfortunately", "alas". Describe what the
  device does. A judgement is the author's voice: it belongs to them, never introduce one.
- Every bullet and every numbered item starts with a capital letter, like any sentence. The rule
  also applies to lists in table cells.
- A write goes *to* a location, never *in*: `a write to the edit buffer`. A value is *in* the area:
  `the contrast in the global settings`.
- A section title does not repeat its chapter title: `Edit buffer commands` → `Global settings` and
  `Preset`, not `The global edit buffer commands`.
- When a sentence describes 2 opposing or parallel concepts, both are in bold: `*edit buffer*` /
  `*user preset*`, `*RAM*` / `*flash memory*`. The bold carries the contrast, the sentence stays short.
- Designate rather than count: `a type`, `a control`, `a field`, never `1 type`, `1 control`, `1 field`.
  A digit is used only for a real quantity: `5 transport buttons`, `2 addresses`, `1 byte`.
- Possession: when A owns B, English prefers `A's B`: `the record's fields`, `the control's record`,
  `the field's address`. Never `the fields of a record`, `the record of a control`, `the address of a
  field`: possessive `of` is a calque from French, the classic trap for French speakers. `of` remains
  for counts and sets: `the number of values`, `the 17 colours of a pad`.
- `for instance`, never `for example` (a calque from French), and at the start of the sentence:
  `For instance, the Type of a switch is 1 byte…`, not `The Type of a switch, for example, is…`.

### Tables

- Never glue 2 tables side by side to avoid a long vertical table: no 4-column table
  `value / name / value / name`. A series of pairs reads in 1 single vertical table, 1 pair per row.
  The old 4-column version of "The Touch curves" in the Ensoniq VFX book is the example not to
  reproduce.
- A table that compares 2 parameters on the same row of values (for example `FS1` and `FS2`) remains a
  3-column table: it is not 2 glued tables.
- A large table can break across 2 pages: it remains in an ordinary `figure`. A small table whose
  caption must stay attached goes in `kfigure`.

### Bytefields

- A bytefield describes the real MIDI frame, not the decoded payload: each field has the exact width
  it occupies on the wire. A logical byte encoded in nibbles occupies 2 MIDI bytes, not 1.
- The granularity of a MIDI frame bytefield is the byte: the header numbers bytes (`0`, `1`, `2`…),
  never bits (`0`, `8`, `16`…). A bit scale makes sense only for an isolated bit field.
- The `bpr` covers exactly the MIDI bytes drawn: header, fields and `F7` included. A payload that is
  too long can be replaced by a `…` field with its size in the body, but the row leaves no empty
  bit. If 8 bits remain, group them into 1 single empty byte, never into 8 bit cells.
- An example message is drawn with a bytefield, even when it fits in a code block. A payload that is
  too long uses an ellipsis field; the body gives the number of omitted bytes. The caption stays a
  short title and carries no size.

### Vocabulary

- `MIDI message` or `SysEx message` for a complete message; `nibble`, never `quartet`.
- `MIDI frame` is forbidden. The chapter that describes the message format is called `MIDI Protocol`.
  The word `frame` remains reserved for the images of a Z-plane filter.
- `layout` never stands alone: specify what is being discussed (`memory layout`, `data layout`). A
  technical document leaves no implied meaning, even at the cost of a heavier style.
- A *device ID* is the address by which SysEx designates the recipient of a message: it selects the
  machine and distinguishes several machines on the same bus. It is not a MIDI channel, and it has
  nothing to do with a channel: never present a channel as a device ID, nor describe one in terms of
  the other.
- The vocabulary specific to a device (*edit buffer*, *user preset*, *memory space*, command names)
  is in the book's `AGENTS.md`.

### Numbers and hexadecimal

- Never give the decimal value of a field encoded in nibbles: that number is meaningless, nibbles are
  an encoding. Give the meaning of the parameter (`100.0` BPM), or the nibbles themselves.
- Explain a checksum in hexadecimal only: `0x80 - 0x76 = 0x0A`, never `128 - 118 = 10`.
- In a calculation, every hexadecimal literal carries `0x`: `-(0x57 + 0x10) & 0x7F = 0x19`, never
  `-(57 + 10) & 0x7F`. Never mix prefixed and unprefixed hexadecimal in the same expression. Bytes as
  they appear in a MIDI frame keep their bare form (`05 00 00 00`, `0A`).
- Never dump a payload as a hexadecimal string in prose: draw it with a bytefield, or refer to the
  table that shows it.
- A hexadecimal frame never goes in a numbered code block: line number `1` appears before the frame.
  Draw it with a bytefield, or put it in a `#nonum[...]` block that removes the line numbers.

### Code blocks

- No code block shows line numbers, unless it contains real C or Java source code (not pseudo-code,
  not a file structure, not a diagram).
- A frame, a structure, pseudo-code or a diagram goes in `#nonum[...]` around the block.
- When numbering adds nothing, prefer a bullet list to a code block.

### Addresses

- Addresses are always the packed ones, those that travel in the MIDI frame. A series of bytes alone
  (a frame, an address column, a bytefield) is written bare: `05 00 01 50`. In a sentence, even in a
  table cell, the 4 packed bytes are written as one single literal: `0x05000150`. The unpacked address
  (`0x050000D0`) appears only where the book explains the difference between the 2 forms. Templates
  follow the same rule: `0x06nn0000`, never `06 nn 00 00`.
- A column of packed addresses carries the address of the first byte of the block, never a start and
  an end: `05 00 01 50`, never `05 00 01 50`..`05 00 01 7F`.
- Every column of packed addresses has its packed size column when a frame transports that size, in
  the same bare form: `00 00 01 70`. The SE-02 sends a 4-byte size in `RQ1`, so its tables have a
  `Packed size` column. A read count, on the other hand, fits in 1 byte (127 at most): the AKAI has
  no packed size, its tables have a `Size` column.
- A table that shows the 2 forms puts them side by side: `Packed address`, then `Packed size`, then
  `Size` when the table also gives the length in bytes. No other column is inserted between them.
- The packed address column and, when the book has one, its packed size column are the only places
  where an address or a size loses the `0x` prefix.

### Commands

- Name the command in the text (`RQ1`, `QGLOB`); its code (`11`, `20`) appears only in a table that
  lists the codes. Never "send the payload with command `12`".
- When the manufacturer gives no short name for a command, invent 1 in uppercase, short and
  meaningful, and use it everywhere: table, prose and cross-references. The manual's descriptive name
  can remain in plain text next to it, 1 time.
- A command carries the `CMD_` prefix, a dump message the `DMP_` prefix (or `C_` and `D_` when width
  requires it). Other messages, such as errors, carry `MSG_`. Examples: `CMD_QPROGRAM`,
  `DMP_PROGRAM`, `MSG_ERROR`.
- Never put a direction column (`host to VFX`, `VFX to host`) in a command table: the same command
  often serves in both directions. Describe the role of the command, and name the answer message in
  an `Answer` column (or in the text), never by a direction.
- The answer to a request is a dump: the same bytes sent back to the device write the object. The book
  says it 1 time, in the commands chapter, and refers to it afterwards.

### Captions

- A figure or table caption is a short title, for example "Writing the system block", "DT1 example"
  or "The 16 steps of the first factory pattern".
- When a figure draws a command, the caption names it.
- A caption contains neither data (payload, checksum, addresses, hexadecimal values) nor an
  explanatory sentence. Those details go in the body of the text, before or after the figure.

### Content

- A book describes the device, never the investigation that produced it: do not cite the firmware,
  its code, a decompilation, a disassembly or a reverse engineering report. That material serves to
  establish the facts; the text states them as the behaviour and the layout of the machine.
- Never create unnecessary redundancy. When a table, a figure or a section has already established a
  simple concept, the rest does not repeat it: it adds a consequence, an exception or an example. A
  section that only restates a neighbouring table is deleted.
- Never aggregate unrelated subjects in the same chapter or section. A chapter describes 1 coherent
  structure: 1 address block, 1 function, or 1 object. A different offset base or a different
  function opens a new chapter, even if it is short. Proximity in the patch is not a reason to group.

## Compilation

The Typst project cannot read `../common` if the root is not declared: `--root` is **mandatory**.

Always pass the book's `main.typ` entry point, never a chapter. A compilation error is read, checked
against the source file, then fixed.

```powershell
cd books/src/main/typst
typst compile --root . kurzweil/main.typ kurzweil-sysex-guide.pdf
typst compile --root . roland-se-02/main.typ roland-se02-sysex-guide.pdf
typst compile --root . akai-mpk261/main.typ akai-mpk-261-sysex-guide.pdf
typst compile --root . boss-ds-330/main.typ boss-ds-330-sysex-guide.pdf
typst compile --root . novation-summit/main.typ novation-summit-sysex-guide.pdf
typst compile --root . evolution-evs1/main.typ evolution-evs1-sysex-guide.pdf
typst compile --root . emu-morpheus/main.typ emu-morpheus-ultraproteus-sysex-guide.pdf
typst compile --root . ensoniq-vfx/main.typ ensoniq-vfx-sysex-guide.pdf
typst compile --root . m-audio-venom/main.typ m-audio-venom-sysex-guide.pdf
```

Or all nine books at once, with PDFs named by the `pdf` key of each file in
`books/config/books/`, in `books/target/`:

```powershell
mvn clean package -f books/pom.xml
```

The PDFs are produced **without accessibility tags** (`--no-pdf-tags`, in `CompileTypstBooks.java`):
the Typst structure tree accounts for about two thirds of the file (2.5 MB → 0.9 MB for the AKAI).
The hierarchical bookmarks (`/Outlines`), the internal links, the language and the text remain intact;
only the semantic tree read by screen readers disappears. Remove the argument to produce a PDF/UA, at
the cost of size.

### Compiling only one book

No profile is needed: `-Dbooks.only` is passed as-is to `CompileTypstBooks` and to
`GenerateBookCovers`. Its value is the configuration file name, without `.yaml`. One book read, one
PDF compiled, one cover regenerated:

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=akai-mpk261" package
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=kurzweil" package
```

Several books are separated by a comma, always quoted under PowerShell:
`-Dbooks.only=kurzweil,roland-se-02`. Without the option, every book compiles, which is what CI does.
Adding a book therefore requires no POM change: a file in `config/books/` and its id are enough.

The SVG artwork changes rarely. Its generation is a Java program (`java GenerateSvgBackgrounds.java`,
source-file mode) that compares `config/themes.yaml` and its own source with the `generated/.stamp`
fingerprint: when nothing has changed it rewrites nothing. It still costs a Java startup (~1.5 s);
`mvn clean` keeps the folder (it is a cache), so `mvn clean package` does not regenerate the images.
A missing image or a stale `.stamp` triggers the regeneration.

Note: `typst watch` on a file in a sub-directory requires the same `--root .` option.
