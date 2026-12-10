// =============================================================================
// Entry point of the book "Yamaha TG-500 Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters) next to this file:
//
//   yamaha-tg500/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the 2 AWM2 units, the objects, the scope
//     part1-history.typ           the AWM2 engine, the SY85, the TG500, the studio
//     part1-hardware.typ          the CPUs, the wave ROM, the generation chains
//     part1-frames.typ            the commands, the bulk header, the checksum
//     part1-addressing.typ        the play modes, the tables TT, the banks
//     part1-transfers.typ         CMD_REQUEST, the reception of CMD_BULK
//     part2-voice.typ             the 206-byte voice, effect slots, name
//     part2-effects.typ           the 91 effect types and their 8 parameters
//     part2-wave-pitch.typ        the waveform, the pitch, the level, the controllers
//     part2-envelope-filter.typ   the AEG, the FEG, the filter and the LFO
//     part2-drum.typ              the 675-byte drum voice and its 2 edit buffers
//     part3-performance.typ       the 256-byte performance and its 4 layers
//     part3-multi.typ             the 254-byte multi and its 16 instruments
//     part4-setup.typ             the 32-byte setup and the program change table
//     part5-sampling.typ          CMD_SDS, the 0040SA block, the Sector101 modules
//     part6-examples.typ          complete messages for the common operations
//     part6-cautions.typ          the points that lose data or a transfer
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tg500/main.typ target/yamaha-tg500-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "slate")

#show: init.with(
  title: "Yamaha TG-500",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/yamaha-tg500.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#5b7fa6"),
    cover-background: rgb("#5b7fa6").lighten(82%),
    heading-background: rgb("#5b7fa6").lighten(90%),
  ),
  copyright: copyright-notice(edition: "First draft, December 2026"),
  list-of-figure-title: "List of Figures",
  list-of-table-title: "List of Tables",
  supplement-chapter: "Chapter",
  supplement-part: "Part",
  part-style: 0,
  outline-depth: 4,
)
// The blocks of this book are messages and parameter tables, not source code:
// the language tag of codly (`text`) is noise in their top right corner.
#codly(display-name: false)

#include "part1-overview.typ"
#include "part1-history.typ"
#include "part1-hardware.typ"
#include "part1-frames.typ"
#include "part1-addressing.typ"
#include "part1-transfers.typ"
#include "part2-voice.typ"
#include "part2-effects.typ"
#include "part2-wave-pitch.typ"
#include "part2-envelope-filter.typ"
#include "part2-drum.typ"
#include "part3-performance.typ"
#include "part3-multi.typ"
#include "part4-setup.typ"
#include "part5-sampling.typ"
#include "part6-examples.typ"
#include "part6-cautions.typ"
