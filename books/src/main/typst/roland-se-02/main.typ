// =============================================================================
// Entry point of the book "Roland SE-02 Sysex format".
//
// Same layout as the other books: shared code in ../common, everything which is
// specific to this book (chapters, pictures) next to this file:
//
//   roland-se-02/
//     main.typ                this file
//     lib.typ                 helpers of the chapters
//     part1-overview.typ
//     part1-history.typ      the Boutique line, Studio Electronics, the SE-02
//     part1-hardware.typ      the 2 boards, the Cortex-M, the analog voice
//     part1-sysex.typ
//     part2-encodings.typ
//     part2-system.typ
//     part3-patch-block.typ
//     part3-patch-params.typ
//     part4-seq-params.typ
//     part4-seq-patterns.typ
//     part4-seq-songs.typ
//     assets/                 screenshots used by the chapters (create it if needed)
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/roland-se-02/main.typ target/roland-se02-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *

#let book-theme = sys.inputs.at("book-theme", default: "red")

#show: init.with(
  title: "Roland SE-02",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/roland-se-02.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#c8102e"),
    cover-background: rgb("#c8102e").lighten(78%),
    heading-background: rgb("#c8102e").lighten(84%),
  ),
  copyright: copyright-notice(edition: "First draft, November 2026"),
  list-of-figure-title: "List of Figures",
  list-of-table-title: "List of Tables",
  supplement-chapter: "Chapter",
  supplement-part: "Part",
  part-style: 0,
  outline-depth: 4,
)

#include "part1-overview.typ"
#include "part1-history.typ"
#include "part1-hardware.typ"
#include "part1-sysex.typ"
#include "part2-encodings.typ"
#include "part2-system.typ"
#include "part3-patch-block.typ"
#include "part3-patch-params.typ"
#include "part4-seq-params.typ"
#include "part4-seq-patterns.typ"
#include "part4-seq-songs.typ"
