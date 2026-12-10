// =============================================================================
// Entry point of the book "Ensoniq VFX Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters) next to this file:
//
//   ensoniq-vfx/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the instrument, the 3 blocks, the conventions
//     part1-history.typ           Yannes, Mauchly and the Transwave, the Mirage, the VFX, the Fizmo
//     part1-machine.typ           the 68000, OTIS, ESP, the memory map, the voices
//     part1-frames.typ            the message, the device ID, the nibble encoding
//     part1-commands.typ          the 11 command messages and the error messages
//     part1-dumps.typ             the 6 dump types and their sizes
//     part1-midi.typ              channels, modes, controllers, program change
//     part2-program.typ           the 530 bytes of a program
//     part2-voice.typ             the 83-byte voice model and its packed nibbles
//     part2-globals.typ           the 32 global bytes and the patch selects
//     part2-preset.typ            the 48-byte preset, its mirror layout
//     part2-multiset.typ          the 623-byte Multi-Set
//     part2-tracks.typ            the 287-byte Track Parameters
//     part2-parameters.typ        the 39 pages of the parameter path
//     part2-values.typ            the names of the enumerated parameters
//     part3-waves.typ             the 109 waveforms and their 10 classes
//     part3-effects.typ           the 22 effect types and their parameters
//     part4-examples.typ          complete messages for the common operations
//     part4-errata.typ            the manual errata, the limits, the versions
//     assets/                     pictures used by the chapters
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/ensoniq-vfx/main.typ target/ensoniq-vfx-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "teal")

#show: init.with(
  title: "Ensoniq VFX",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/ensoniq-vfx.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#0f9e94"),
    cover-background: rgb("#0f9e94").lighten(80%),
    heading-background: rgb("#0f9e94").lighten(88%),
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
#include "part1-machine.typ"
#include "part1-frames.typ"
#include "part1-commands.typ"
#include "part1-dumps.typ"
#include "part1-midi.typ"
#include "part2-program.typ"
#include "part2-voice.typ"
#include "part2-globals.typ"
#include "part2-preset.typ"
#include "part2-multiset.typ"
#include "part2-tracks.typ"
#include "part2-parameters.typ"
#include "part2-values.typ"
#include "part3-waves.typ"
#include "part3-effects.typ"
#include "part4-examples.typ"
#include "part4-errata.typ"
