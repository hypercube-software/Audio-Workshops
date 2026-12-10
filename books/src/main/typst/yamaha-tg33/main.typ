// =============================================================================
// Entry point of the book "Yamaha TG-33 Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters) next to this file:
//
//   yamaha-tg33/
//     main.typ                       this file
//     lib.typ                        helpers of the chapters
//     part1-history.typ              Part I: the Prophet VS, Sequential, the vector of the TG-33
//     part1-overview.typ             Part I: the instrument, the data model, block and access
//     part1-hardware.typ             the CPU, the memories, the gate arrays
//     part1-frames.typ               the commands, the frames, the checksum
//     part2-voice.typ                Part II: The voice block (BULKDMP)
//     part2-elements.typ             Voice parameters (WPARAM)
//     part2-vector.typ               the vector speed and the 50 steps
//     part4-sy22.typ                 SY22 voice compatibility
//     part3-multi-block.typ          Part III: The multi block (BULKDMP)
//     part3-multi-params.typ         The multi parameters (WPARAM)
//     part3-system-block.typ         Part IV: The system block (BULKDMP)
//     part3-system-params.typ        The system parameters (WPARAM)
//     part4-bulk.typ                 The BULKDMP command, the 7 types, the requests
//     part4-examples.typ             Complete messages
//     part4-cautions.typ             Cautions
//     part4-enums.typ                Enumerations
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tg33/main.typ target/yamaha-tg33-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "violet")

#show: init.with(
  title: "Yamaha TG-33",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/yamaha-tg33.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#9D5BC4"),
    cover-background: rgb("#9D5BC4").lighten(82%),
    heading-background: rgb("#9D5BC4").lighten(90%),
  ),
  copyright: copyright-notice(edition: "First draft, December 2026"),
  list-of-figure-title: "List of Figures",
  list-of-table-title: "List of Tables",
  supplement-chapter: "Chapter",
  supplement-part: "Part",
  part-style: 0,
  outline-depth: 4,
)
// The blocks of this book are messages and tables of bytes, not source code:
// the language tag of codly (`text`) is noise in their top right corner.
#codly(display-name: false)

#include "part1-overview.typ"
#include "part1-history.typ"
#include "part1-hardware.typ"
#include "part1-frames.typ"
#include "part2-voice.typ"
#include "part2-elements.typ"
#include "part2-vector.typ"
#include "part4-sy22.typ"
#include "part3-multi-block.typ"
#include "part3-multi-params.typ"
#include "part3-system-block.typ"
#include "part3-system-params.typ"
#include "part4-bulk.typ"
#include "part4-examples.typ"
#include "part4-cautions.typ"
#include "part4-enums.typ"
