// =============================================================================
// Entry point of the book "E-mu Morpheus & UltraProteus Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters, pictures) next to this file:
//
//   emu-morpheus/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the 2 machines, the preset model, the editor, the conventions
//     part1-history.typ           Rossum, the samplers, the Z-plane filter
//     part1-hardware.typ          the 68020, the 2 ROMs, the Z-plane filter, the panels
//     part1-frames.typ            the message, the device ID, the product ID, the commands
//     part1-encodings.typ         the 14-bit words, the names, the checksum
//     part2-layout.typ            the 278 words of a preset
//     part2-layers.typ            the 2 layers of 35 words and their filter
//     part2-modulation.typ        patchcords, LFOs, function generators, Aux Env
//     part2-waves.typ             the 242 Morpheus and 470 UltraProteus waveforms
//     part2-filters.typ           the 197 and 288 Z-plane filters
//     part2-hyperpreset.typ       the 237 words of a hyperpreset and its 16 zones
//     part2-editing.typ           the 02/03 parameter path, edit buffer, Compare Mode
//     part3-banks.typ             the 5 banks, CC32 and program change
//     part3-midimap.typ           the 360 words of a midimap, the 16 channels, FX A/B
//     part3-globals.typ           the global parameters 256 to 326
//     part3-maps.typ              the 4 program maps and the tuning table
//     part3-lists.typ             the 0E, 56, 12, 50, 52, 54, 0A and 0C requests
//     part4-shared.typ            what a Morpheus preset and an UltraProteus share
//     part4-mapping.typ           the 242-waveform correspondence, table included
//     part4-converting.typ        converting a bank, delivering it, checking it
//     part5-examples.typ          complete messages for the common operations
//     assets/                     pictures used by the chapters
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/emu-morpheus/main.typ target/emu-morpheus-ultraproteus-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "indigo")

#show: init.with(
  title: "E-mu Morpheus & UltraProteus",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/emu-morpheus.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#5656ff"),
    cover-background: rgb("#5656ff").lighten(80%),
    heading-background: rgb("#5656ff").lighten(88%),
  ),
  copyright: copyright-notice(edition: "First draft, December 2026"),
  list-of-figure-title: "List of Figures",
  list-of-table-title: "List of Tables",
  supplement-chapter: "Chapter",
  supplement-part: "Part",
  part-style: 0,
  outline-depth: 4,
)
// The blocks of this book are messages and formulas, not source code: the
// language tag of codly (`text`) is noise in their top right corner.
#codly(display-name: false)

#include "part1-overview.typ"
#include "part1-history.typ"
#include "part1-hardware.typ"
#include "part1-frames.typ"
#include "part1-encodings.typ"
#include "part2-layout.typ"
#include "part2-layers.typ"
#include "part2-modulation.typ"
#include "part2-waves.typ"
#include "part2-filters.typ"
#include "part2-hyperpreset.typ"
#include "part2-editing.typ"
#include "part3-banks.typ"
#include "part3-midimap.typ"
#include "part3-globals.typ"
#include "part3-maps.typ"
#include "part3-lists.typ"
#include "part4-shared.typ"
#include "part4-mapping.typ"
#include "part4-converting.typ"
#include "part5-examples.typ"
