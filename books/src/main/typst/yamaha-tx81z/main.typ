// =============================================================================
// Entry point of the book "Yamaha TX-81z Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters) next to this file:
//
//   yamaha-tx81z/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the data model and the scope
//     part1-history.typ           Chowning, the DX7, the 4-operator branch, Lately Bass
//     part1-hardware.typ          the YM2414, the CPU, the memories, the outputs
//     part1-frames.typ            the 3 commands, the checksum, the remote switch
//     part1-addressing.typ        the edit buffers, the banks, the memories
//     part2-overview.typ          the 3 voice formats and the 2 edit buffers
//     part2-vced.typ              the 93-byte VCED block
//     part2-aced.typ              the 23-byte ACED block
//     part2-vmem.typ              the 128-byte VMEM block
//     part3-pced.typ              the 110-byte PCED block
//     part3-pmem.typ              the 76-byte PMEM block
//     part3-system.typ            the 27-byte system block
//     part3-effects.typ           the 55-byte effect block
//     part3-micro-tuning.typ      the octave and full-keyboard tables
//     part3-program-table.typ     the program change table
//     part4-requests.typ          the dump requests
//     part4-examples.typ          complete messages
//     part4-cautions.typ          the points that lose data
//     part4-dx-compatibility.typ  VCED against ACED and VMEM
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-tx81z/main.typ target/yamaha-tx81z-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "crimson")

#show: init.with(
  title: "Yamaha TX-81z",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/yamaha-tx81z.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#d02040"),
    cover-background: rgb("#d02040").lighten(82%),
    heading-background: rgb("#d02040").lighten(90%),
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
#include "part2-overview.typ"
#include "part2-vced.typ"
#include "part2-aced.typ"
#include "part2-vmem.typ"
#include "part3-pced.typ"
#include "part3-pmem.typ"
#include "part3-system.typ"
#include "part3-effects.typ"
#include "part3-micro-tuning.typ"
#include "part3-program-table.typ"
#include "part4-requests.typ"
#include "part4-examples.typ"
#include "part4-cautions.typ"
#include "part4-dx-compatibility.typ"
