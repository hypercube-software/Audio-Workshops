# Books

Typst documentation for the instruments supported by Audio-Workshops.
One book = one sub-directory of `books/src/main/typst` whose entry point is always `main.typ`.
The final PDF name is not imposed by the directory: it is declared in
`books/config/books/<book>.yaml` (key `pdf`, for example `kurzweil-sysex-guide.pdf`).

This file contains only what the 16 books share. Each book can have its own `AGENTS.md`, next to its
`main.typ`: it lists its files, its Typst helpers and its own writing rules. The writing rules
shared by the whole repository are in the root `AGENTS.md`; they apply to the 16 books.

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

## Adding a book

Do not read the other books to write a new one. `m-audio-venom/` is the reference: it is recent, it
uses the shared settings and helpers without a local copy, and its chapters are short and regular.

Read only these 4 files before writing:

- `m-audio-venom/main.typ` (entry point, `init`, theme, `include` list);
- `m-audio-venom/lib.typ` (the local helpers worth copying: `ptable`, `head`, `kfigure`, `frame`);
- `m-audio-venom/part1-frames.typ` (a chapter with frames and tables);
- this file.

Never read the other books, their `AGENTS.md` or their chapters: a pattern found in 15 places is
not more correct, it only costs tokens. Copy the reference, then keep only the helpers the new book
actually uses.

The minimum to add a book:

1. `config/books/<id>.yaml` (see *Book configuration*).
2. `config/themes.yaml`: a theme entry with its own `seed`, unless the book reuses an existing theme.
3. `src/main/typst/<id>/`: `main.typ`, `lib.typ`, the chapter files, and its `AGENTS.md`.
4. A `<book-card>` in the chapter of its brand in `site/docs/workshop/midi-sysex.md`: the table is generated
   from the configuration, the card is not.
5. The rows of *The 16 books*, of *Structure* and of *Compilation* in this file.

## The 16 books

| Book | Directory | Theme | Id `books.only` | PDF |
|------|-----------|-------|-----------------|-----|
| Inside V.A.S.T Data model (K2600) | `kurzweil/` | blue | `kurzweil` | `kurzweil-sysex-guide.pdf` |
| Roland SE-02 Sysex format | `roland-se-02/` | red | `roland-se-02` | `roland-se02-sysex-guide.pdf` |
| AKAI MPK-261 Sysex and Memory Reference | `akai-mpk261/` | green | `akai-mpk261` | `akai-mpk-261-sysex-guide.pdf` |
| Boss DS-330 Sysex format | `boss-ds-330/` | purple | `boss-ds-330` | `boss-ds-330-sysex-guide.pdf` |
| Novation MiniNova Sysex Format Reference | `novation-mininova/` | ocean | `novation-mininova` | `novation-mininova-sysex-guide.pdf` |
| Novation Summit Sysex Format Reference | `novation-summit/` | azure | `novation-summit` | `novation-summit-sysex-guide.pdf` |
| Evolution EVS-1 Sysex Format Reference | `evolution-evs1/` | amber | `evolution-evs1` | `evolution-evs1-sysex-guide.pdf` |
| E-mu Morpheus & UltraProteus Sysex Format Reference | `emu-morpheus/` | indigo | `emu-morpheus` | `emu-morpheus-ultraproteus-sysex-guide.pdf` |
| Ensoniq VFX Sysex Format Reference | `ensoniq-vfx/` | teal | `ensoniq-vfx` | `ensoniq-vfx-sysex-guide.pdf` |
| M-Audio Venom Sysex Format Reference | `m-audio-venom/` | orange | `m-audio-venom` | `m-audio-venom-sysex-guide.pdf` |
| Yamaha TX-81z Sysex Format Reference | `yamaha-tx81z/` | crimson | `yamaha-tx81z` | `yamaha-tx81z-sysex-guide.pdf` |
| Yamaha TG-500 Sysex Format Reference | `yamaha-tg500/` | slate | `yamaha-tg500` | `yamaha-tg500-sysex-guide.pdf` |
| Yamaha TG-33 Sysex Format Reference | `yamaha-tg33/` | violet | `yamaha-tg33` | `yamaha-tg33-sysex-guide.pdf` |
| Yamaha TQ-5 Sysex Format Reference | `yamaha-tq5/` | magenta | `yamaha-tq5` | `yamaha-tq5-sysex-guide.pdf` |
| Yamaha CS1x Sysex Format Reference | `yamaha-cs1x/` | cobalt | `yamaha-cs1x` | `yamaha-cs1x-sysex-guide.pdf` |
| Yamaha CS2x Sysex Format Reference | `yamaha-cs2x/` | steel | `yamaha-cs2x` | `yamaha-cs2x-sysex-guide.pdf` |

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
      xg/                        # Shared Yamaha XG chapters, split by XG version
      gs/                        # Shared Roland GS chapters, split by GS version
      sample.bib
    kurzweil/                    # One book: its chapters, assets, AGENTS.md
    roland-se-02/
    akai-mpk261/
    boss-ds-330/
    novation-mininova/
    novation-summit/
    evolution-evs1/
    emu-morpheus/
    ensoniq-vfx/
    m-audio-venom/
    yamaha-tx81z/
    yamaha-tg500/
    yamaha-tg33/
    yamaha-tq5/
    yamaha-cs1x/
    yamaha-cs2x/
    playground/                  # Sandbox (not versioned)
```

The shared artwork is generated in `common/assets/generated/` (sub-directories `blue/`, `red/`,
`green/`, `purple/`, `azure/`, `amber/`, `indigo/`, `teal/`, `orange/`, `crimson/`, `slate/`,
`violet/`, `magenta/`, `cobalt/`, `steel/`, `ocean/`) by `src/main/generator/GenerateSvgBackgrounds.java`, and exposed by
`settings.typ` as `*-book-cover`, `*-chapter-banner`, `*-outline-banner` and `*-bands-banner`.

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
| `cover`        | Site cover WebP path, relative to `books/`                    |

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
cover: ../site/docs/workshop/assets/akai-mpk-261-sysex-guide-cover.webp
```

The `>-` block folds the description onto one logical line; `|` keeps the line breaks. Paths are
relative to the `books/` module, never to the current directory: the build works from the repository
root as well as from `books/`. Adding a book = adding a file here and a directory under
`src/main/typst/`, without touching the POM.

## Docsify books page

`src/main/generator/GenerateDocsifyBooksPage.java` reads `config/books/*.yaml` and rewrites 2 things:

- in `site/docs/workshop/sysex-guides.md`, the block between
  `<!-- BEGIN BOOKS TABLE -->` and `<!-- END BOOKS TABLE -->`;
- in `site/docs/workshop/midi-sysex.md`, every `<book-card>...</book-card>` element, matched by its
  `pdf` attribute.

The PDFs are copied by `doc.yml` into `site/docs/books/`, so the generated table and cards link to
`../books/<pdf>`. The table points manufacturer links to the chapters of `midi-sysex.md`.

It runs at `generate-resources`, right after the books are compiled. The table columns are Cover,
Manufacturer, Device, Title, Description, Pages and Download; rows are sorted by brand, then device.
The Pages count is read from the compiled PDF in `books/target/`, so a book left out of a
`-Dbooks.only` build keeps the count already written in the page. A card title is `title`, an em
dash, `subtitle` and a final period. Never edit the block or the cards by hand: change the book YAML
and rebuild.

The generator rewrites the cards it finds; it cannot guess where a missing one belongs. A configured
book with no `<book-card>` is therefore reported as a warning at build time, and its download button
is absent from the site until the card is added.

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
`part-style:`, `outline-depth:`, `figure-numbering:` (`"1"`, the default, numbers figures and tables
continuously across the whole book; `"1.1"` restores per-chapter numbering and resets at each part).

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
| `frame(figure, ..fields)` | Bytefield with its colour legend (`evolution-evs1`, `novation-mininova`, `novation-summit`) |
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

## Structural changes

**The structure of a book belongs to the user. The agent never changes it on its own initiative:
the user alone decides it.**

- A structural change is adding, removing, renaming, splitting, merging or reordering a part, a
  chapter, a section, a file, or moving content from one of them to another. Moving content to
  change the pagination of a book is a structural change.
- The agent edits what the user asked for, inside the structure it was given. When the work seems
  to require a structural change, it names the chapter and the section, says why, and waits for the
  user's decision.
- A defect found on the way — a table split across 2 pages, a half-empty page, a chapter that would
  read better elsewhere — is reported with its page or section and left untouched. "It would look
  better" is never an authorization.
- An instruction covers only what it names: "add a photo to the hardware chapter" authorizes a
  photo, not the reordering of that chapter.
- A build error, a broken cross-reference or a rule violation inside the requested edit is not a
  structural change: fix it in place and report it.
- Never chase a page break. The layout is a consequence of the text, never a reason to move the
  text.
- This rule follows a session where the agent reordered sections and moved content between chapters
  to fill pages, without being asked, on 2026-12-10, and must never be broken again.

## Writing rules

These rules apply to the 16 books. They cover the published text: prose, titles, captions and table
cells.

### Prose and titles

- The text refers to itself as *this guide*: `This guide gives the frame`, never `The book gives the
  frame`, and never `the book`. `the` points to an object outside the text, which the guide is not.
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
- Two contrasting facts in 1 sentence are linked by `whereas` or `however`, never listed with a
  semicolon: `The play mode must match for CMD_PARAM, whereas CMD_BULK writes the memory whatever
  the mode`, not `... for CMD_PARAM; CMD_BULK writes ...`.
- Never judge: no "this is confusing", "this is ugly", "unfortunately", "alas". Describe what the
  device does. A judgement is the author's voice: it belongs to them, never introduce one.
- Every bullet and every numbered item starts with a capital letter, like any sentence. The rule
  also applies to lists in table cells.
- The name of a byte is in bold: `the *format* byte`, `the *command* byte`, `the *low* byte`. The word
  `byte` alone stays plain, and a count keeps its digits without bold (`93 bytes`, `2 bytes`).
- A name cited in prose is in double quotes: `A reverb stores "Rev. Time" in slot 1`, not `A reverb
  stores Rev. Time in slot 1`. The rule covers a parameter, a page and a displayed label. A command
  code keeps its code font, and a concept of the guide keeps its italics.
- A write goes *to* a location, never *in*: `a write to the edit buffer`. A value is *in* the area:
  `the contrast in the global settings`.
- A section title does not repeat its chapter title: `Edit buffer commands` → `Global settings` and
  `Preset`, not `The global edit buffer commands`.
- When the chapter introduction states the role of a command, a section title names the step, not
  the command again: `The request`, `The answer`, `Reception`, not `CMD_REQUEST`, `The answer to
  CMD_REQUEST`, `Reception of CMD_BULK`.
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

- A parameter table orders `Offset`, `Param`, `Size`, then the name and the range: the size follows the
  parameter number, never precedes it.
- A range cell gives the values the field accepts, not only their names when the mapping is not
  obvious: `0 = channel, 1 = key`, not `Channel or key`. An enumerated field lists every value and its
  name, as a bullet list in the cell; the row grows to fit it.
- A parameter carried on several bytes is written at its first offset, and the table adds a `Size`
  column that gives the bytes its row covers: `2` for a 2-byte parameter, `1` for a 1-byte parameter,
  `8` for a name of 8 characters. Never write `120–121` in the offset column. Every parameter table
  carries the column, even when every value is `1`.
- A parameter table has no `Mask` or `Shift` column. A byte that carries a bitfield is drawn as a
  bytefield with 1 cell per bit; in the parameter table it is 1 named entry at its offset, never 1
  row per bit. For instance, the trigger bits at one byte give the single row `Envelope triggers`,
  and the bytefield carries the bit labels and ranges.
- A bipolar field gives its bias in the table: `value = raw + bias`, where `raw` is the value of the
  field byte or of its bit cells.
- Never glue 2 tables side by side to avoid a long vertical table: no 4-column table
  `value / name / value / name`. A series of pairs reads in 1 single vertical table, 1 pair per row.
  The old 4-column version of "The Touch curves" in the Ensoniq VFX book is the example not to
  reproduce.
- A table that compares 2 parameters on the same row of values (for example `FS1` and `FS2`) remains a
  3-column table: it is not 2 glued tables.
- A large table can break across 2 pages: it remains in an ordinary `figure`. A small table whose
  caption must stay attached goes in `kfigure`.

### Bytefields

- A byte that carries bit fields is drawn as a bytefield with 1 cell per bit and a bit scale. The
  fields are labelled in the cells and in the legend; never describe the bits in prose.
- A byte with a single useful bit is not drawn as a bytefield: the table gives it as a `0 to 1`
  field, like `Chorder On` or `Animate 8`.

- A bytefield describes the real MIDI frame, not the decoded payload: each field has the exact width
  it occupies on the wire. A logical byte encoded in nibbles occupies 2 MIDI bytes, not 1.
- The granularity of a MIDI frame bytefield is the byte: the header numbers bytes (`0`, `1`, `2`…),
  never bits (`0`, `8`, `16`…). A bit scale makes sense only for an isolated bit field.
- A message is drawn on 1 row: `bpr` = 8 × the cells drawn, header, fields and `F7` included. A
  35-byte message uses `280`, never `120`.
- A block map, in the chapter that describes the block, is drawn as a hex dump: 16 bytes per row
  (`bpr: 128`). The header numbers the columns `00..0F`; a gutter on the left gives the absolute
  offset of the first byte of each row. The 16-byte header of a named block fills row 0 exactly, so
  no fixed group crosses a row boundary.
- A payload of at most 8 rows is drawn 1:1: it occupies its real columns and `cs` and `F7` then fall
  at their true offsets. A longer payload is drawn on 3 rows and carries `… N bytes …`; the gutter
  entry of the third row is `…`, and the next entry is the true offset of the last row.
- The remainder of the last row is 1 filler cell, never empty bit columns: 1 cell of 11 bytes, not
  88 slivers. A figure that leaves the tail of a row uncovered draws 1 cell per bit.
- The check is `sum(bits) % bpr == 0`: a figure that fails it draws empty bit cells after the last
  field.
- A cell keeps a minimum width, about 6 mm at 8.5 pt: below it, a 1- or 2-character label no longer
  fits with its inset. Turn such a label with the shared `vlabel` helper of `common/settings.typ`
  (`rotate(-90deg, reflow: true, body)`). A label of 3 characters or more never turns: split the
  field into 1-byte cells, shorten the label, or reduce its text size.
- A bytefield contains no `raw`: a backtick in the body, the legend or the caption turns the figure
  into a Listing. Write the bytes as plain text in the cells and the legend.
- An example message is drawn with a bytefield, even when it fits in a code block. A payload that is
  too long uses an ellipsis field; the body gives the number of omitted bytes. The caption stays a
  short title and carries no size.

### MIDI encoding

- Start from the constraint, stated once: "Since MIDI imposes 7 bits of data on each byte of a
  SysEx message, the 8-bit data of the device must be encoded into 7-bit bytes." Never write
  `7-bit rule`, and never present the constraint as a rule of the device.
- Then name the approaches, in bullets, before saying which one the device uses:
  - *Bit stream*: the 8 bits of each value are cut into a stream of 7-bit bytes, and bit 7 of every
    byte is `0`. The receiver needs a key that locates each value in the stream; the key depends on
    the manufacturer, often on the model.
  - *Nibble*: each 8-bit value is expanded into 2 nibbles, and the nibbles form a stream that fills
    7-bit bytes.
- State the method of the device in 1 sentence after the bullets: "The <device> uses the bit stream
  method." A device that uses both is rare: say which data each method carries.
- Give this presentation to every book, in its encoding chapter or section (the TG-33 titles it
  `The encoding of the data`): the constraint, the 2 methods, the method of the device, the figure,
  then the examples.
- Draw the transformation instead of describing it, with the shared `encoding-figure` helper of
  `common/settings.typ`:
  - the value on 1 row, its MIDI bytes on the row below;
  - the fixed bits at the top of each MIDI byte in grey, labelled `fixed 0`;
  - the data bits in 2 alternating colours, 1 per group when the value splits in more than 2 bytes;
  - a legend under the figure, `bits <hi> to <lo>` then `fixed 0`;
  - the caption `A <N>-bit value and its <M> MIDI bytes`.
  The call is `#encoding-figure("01001000110100", (7, 7), caption: [A 14-bit value and its 2 MIDI
  bytes])`; `groups` gives the data bits of each MIDI byte: `(7, 7)` for a 14-bit value, `(4, 4)` for a
  byte in 2 nibbles, `(7, 7, 7, 7)` for a 28-bit address.
- When the encoding is not a contiguous split (LSB first, a mask byte, a bit placed off the low end),
  draw a local figure with the same 2 rows, the same grey `fixed 0`, the same colours and the same
  legend. A table can stay next to the figure when it gives the real pairs of the device.
- Follow with examples taken from the book: how an address travels, how a parameter value travels.
  Give the encoded bytes and the decoded number, never the prose alone.

### Vocabulary

- `MIDI message` or `SysEx message` for a complete message; `nibble`, never `quartet`.
- The shape of a cycle is a *waveform*: write `waveform`, never `wave`. A command name such as
  `SEND_WAVE` and a page or parameter name of the instrument (`Wave Name`, `Wave Mod Source`) keep
  their spelling.
- A *key* is 1 key of the keyboard. A control of the front panel is a *button*: write `PLAY MODE
  button`, `front-panel button` or `soft button`, never `PLAY MODE key`, `front-panel key` or `soft
  key`. A parameter or a field named `Key` keeps its name when it designates 1 key of the keyboard.
- An *object* is the Kurzweil word for a program, a setup, a sample or a keymap. It belongs to the
  Kurzweil books only: a book about another machine names its data with its own vocabulary (`program`,
  `preset`, `block`, `data`, `memory`).
- `MIDI frame` is forbidden. The chapter that describes the message format is called `MIDI Protocol`.
  The word `frame` remains reserved for the images of a Z-plane filter.
- `layout` never stands alone: specify what is being discussed (`memory layout`, `data layout`). A
  technical document leaves no implied meaning, even at the cost of a heavier style.
- The word *stage* never stands alone: write `effect stage`. A name that contains it (`Rev. Stage 1`)
  keeps its spelling.
- A *device ID* is the address by which SysEx designates the recipient of a message: it selects the
  machine and distinguishes several machines on the same bus. It is not a MIDI channel, and it has
  nothing to do with a channel: never present a channel as a device ID, nor describe one in terms of
  the other.
- A *channel* is the MIDI channel of a message, and nothing else. The 7-bit constraint applies to the
  MIDI stream, to its bytes: write `7-bit MIDI stream`, never `7-bit channel`.
- A message is accepted or refused by a parameter of the memory: name that parameter, give its
  group, subtype, address and sub-address, and say which value enables it. Never invent a mechanism
  between the message and the parameter: no `gate` that opens, no `flag` that unlocks, no metaphor.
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

- A command is named by its code in prose and titles: `CMD_PARAM`, `CMD_BULK`, `DMP_PROGRAM`,
  `MSG_ERROR`. A descriptive name (`parameter change`, `bulk dump`, `write program`) never names a
  command, in the text or in a title.
- The byte pattern of a command (`11`, `20`, `1n 29`) appears only in the table that lists the
  commands. Never "send the payload with command `12`".
- When the manufacturer gives no short code for a command, invent 1 in uppercase, short and
  meaningful, and use it everywhere: table, prose and cross-references.
- A command carries the `CMD_` prefix, a dump message the `DMP_` prefix (or `C_` and `D_` when width
  requires it). Other messages, such as errors, carry `MSG_`. Examples: `CMD_QPROGRAM`,
  `DMP_PROGRAM`, `MSG_ERROR`.
- Never put a direction column (`host to VFX`, `VFX to host`) in a command table: the same command
  often serves in both directions. Describe the role of the command, and name the answer message in
  an `Answer` column (or in the text), never by a direction.
- The answer to a request is a dump: the same bytes sent back to the device write the object. The book
  says it 1 time, in the commands chapter, and refers to it afterwards.

### Captions

- A caption that names a byte or a field adds the object or section it belongs to: `The byte 146 of
  the LFO`, not `The byte 146`. The list of figures reads the caption alone.

- A figure or table caption is a short title, for example "Writing the system block", "DT1 example"
  or "The 16 steps of the first factory pattern".
- When a figure draws a command, the caption names it.
- A caption contains neither data (payload, checksum, addresses, hexadecimal values) nor an
  explanatory sentence. Those details go in the body of the text, before or after the figure.

### Photographs

- A photo credit names the photographer, the source, and the license when the source states one:
  `Photo: Pete Brown, CC BY 2.0, via Wikimedia Commons.` The license and the source are links.
- A photograph with no known internet source carries no credit and no footnote: the caption is the
  title alone.
- Never write that the image was cropped, resized, extracted or otherwise modified. The reader buys a
  book, not a provenance file.
- The license of a photo must be compatible with the repository's **AGPL-3.0-only** license. Read the
  license on the source page and link it; keep the file in `assets/`.
  - Accepted: CC0 and public domain; CC BY, any version; and a photo with **no stated license**, used
    with its credit.
  - Refused: an explicit all rights reserved notice; CC BY-ND and CC BY-NC-ND, which forbid the crop.
  - A CC BY-SA image is used only unmodified: a crop makes it an adaptation that must stay under its
    own ShareAlike license.
- When a photo is modified, the credit stays the same: the license, when there is one, already covers
  the change.

### Sources

- A history chapter is written from 2 inputs, read together before drafting: the public sources of the
  net, and the Audio KB of the author. Neither is enough alone: the KB brings the instrument, its
  place in the line and the names its notes already carry; the net completes the dates, the company,
  the line to its end, the portrait and the reference that establishes each fact.
- The Audio KB is mounted on the local network at `\\joshua\Audio-KB\public\Hardware`. It is an
  Obsidian vault published as a Docsify site: 1 Markdown file per brand, `vintage-*.md` for the
  instruments of the past and `actual-*.md` for the machines the author owns, with the photographs and
  the documents of the period (press releases, notices) in `assets/`.
- Before drafting, read the brand file and collect from it the family, the year, the format (keyboard,
  desktop, rack), the polyphony, the editor, the manual link and the people it names. Then search the
  net for what it leaves open.
- Every fact kept in the chapter is checked against a public source, and the book cites that source,
  never the KB: the KB is a working note, and its scanned documents are read as evidence without being
  cited.
- The KB is never named in a book, neither in the text nor in a credit.
- The path is a machine-local mount. When the share does not answer, the chapter is written from the
  public sources alone.

### History chapter

- Part I opens with a short history chapter, placed **after** Overview and **before** Hardware.
- It is a chapter about people: the founders, the engineer who designed this machine or the
  technology it is known for, the company, the dates, and the line of instruments that leads to this
  one. Name the designer, not only the company: find who invented the feature, not just who sold it.
- It carries no protocol material: no address, no frame, no parameter number.
- Set the people, the models and the key concepts in bold, the way the machine is set: `*Bill
  Mauchly*` designed the *Transwave*. A name quoted in a list of contributors stays plain, and a
  caption keeps the name plain.
- Tell the line to its end: the other products that made the company's success, and the last
  instrument of the brand.
- It may name what a factory sound became known for, and which sound designers worked on the machine.
- It carries 2 or 3 photographs, credited as above.
  - A portrait of a designer comes first when one can be found, and a portrait is a face: a plaque, a
    pair of hands or an object is not a portrait.
  - The photograph of a machine never repeats one already shown in the book.
- It states what is established. It never describes the gaps of the documentation, and every fact it
  gives can be checked against a public source.
- The style stays plain: no metaphor, no formula. Write what the machine is and what the people did,
  in the shortest sentence that carries the fact.
- A sentence that places a machine in its time takes the past tense: `The YS200 was a keyboard with an
  8-track sequencer`. The present stays for what is still true of the instrument today, never for a
  date, an event or a discontinued product.

### Content

- A book describes the device, never the investigation that produced it: do not cite the firmware,
  its code, a decompilation, a disassembly or a reverse engineering report. That material serves to
  establish the facts; the text states them as the behaviour and the layout of the machine.
- Never create unnecessary redundancy. When a table, a figure or a section has already established a
  simple concept, the rest does not repeat it: it adds a consequence, an exception or an example. A
  section that only restates a neighbouring table is deleted.
- Never repeat what a table, a bytefield or a figure already states. No sentence re-explains its
  columns, its offsets, its bytes or its values: do not tell that a `Name` column expands the
  mnemonics, do not list again the code that 3 commands share, do not announce that a dump answers a
  request. A sentence that mirrors the visual is deleted, not reworded.
- The rule holds between sections too: a chapter refers to the section that established a layout
  instead of describing its fields a second time.
- Never aggregate unrelated subjects in the same chapter or section. A chapter describes 1 coherent
  structure: 1 address block, 1 function, or 1 object. A different offset base or a different
  function opens a new chapter, even if it is short. Proximity in the patch is not a reason to group.

## Compilation

A book is rebuilt after **every** modification, before the result is reported. The reader reviews the
PDF, not the source: an edited book whose PDF is older than its source is not delivered. Rebuild the
book just edited, then look at the pages that changed.

The Typst project cannot read `../common` if the root is not declared: `--root` is **mandatory**.

Always pass the book's `main.typ` entry point, never a chapter. A compilation error is read, checked
against the source file, then fixed.

The PDF goes to `books/target/`, next to the one the Maven build writes, and the source tree carries
no build artefact. Overwriting the PDF that Maven produced is expected. Compile from `books/`, so
that the root stays `src/main/typst` and the output keeps the `pdf` name of the book:

```powershell
cd books
typst compile --no-pdf-tags --root src/main/typst src/main/typst/kurzweil/main.typ target/kurzweil-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/roland-se-02/main.typ target/roland-se02-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/akai-mpk261/main.typ target/akai-mpk-261-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/boss-ds-330/main.typ target/boss-ds-330-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/novation-mininova/main.typ target/novation-mininova-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/novation-summit/main.typ target/novation-summit-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/evolution-evs1/main.typ target/evolution-evs1-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/emu-morpheus/main.typ target/emu-morpheus-ultraproteus-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/ensoniq-vfx/main.typ target/ensoniq-vfx-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/m-audio-venom/main.typ target/m-audio-venom-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tx81z/main.typ target/yamaha-tx81z-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tg500/main.typ target/yamaha-tg500-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tg33/main.typ target/yamaha-tg33-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tq5/main.typ target/yamaha-tq5-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-cs1x/main.typ target/yamaha-cs1x-sysex-guide.pdf
typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-cs2x/main.typ target/yamaha-cs2x-sysex-guide.pdf
```

Or all sixteen books at once, with PDFs named by the `pdf` key of each file in
`books/config/books/`, in `books/target/`:

```powershell
mvn clean package -f books/pom.xml
```

The PDFs are produced **without accessibility tags** (`--no-pdf-tags`, in `CompileTypstBooks.java`):
the Typst structure tree accounts for about two thirds of the file (2.5 MB → 0.9 MB for the AKAI).
The hierarchical bookmarks (`/Outlines`), the internal links, the language and the text remain intact;
only the semantic tree read by screen readers disappears. Remove the argument to produce a PDF/UA, at
the cost of size. A direct `typst compile` passes the same argument, so that the PDF it writes has
the size of the delivered one.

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

Note: `typst watch` needs the same `--root src/main/typst` option, and writes to `target/` like the
compile above.
