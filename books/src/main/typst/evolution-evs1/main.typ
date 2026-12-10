// =============================================================================
// Entry point of the book "Evolution EVS-1 Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters, pictures) next to this file:
//
//   evolution-evs1/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the instrument, sounds, banks, groups, conventions
//     part1-history.typ           Evolution Synthesis, Richard Watts, the EVS-1
//     part1-hardware.typ          the 2 chips, the 2 ROMs, the firmware
//     part1-frames.typ            the frame, the 5 command types, the device ID
//     part1-encodings.typ         the nibble encoding, the block sizes, the checksum
//     part1-parameter.typ         Parameter Change, the parameter numbers
//     part1-bulk.typ              the 8 bulk modes, the requests, the reception of a dump
//     part1-remote.typ            Remote Buttons and Error frames
//     part2-layout.typ            the 138-byte sound, name and 128 parameters
//     part2-envelopes.typ         the 4 envelopes, rate, level, nodes and depths
//     part2-lfos.typ              the 2 LFOs and the 9 waveforms
//     part2-modulation.typ        the 4 modulation slots and the 5 depth sources
//     part2-nodes.typ             algorithm, transpose, node parameters
//     part2-algorithms.typ        the 28 algorithms: diagram, description, C listing
//     part3-groups.typ            the 82-byte group, current group and stored group
//     part3-utility.typ           the 7 global settings
//     part3-program-change.typ    the 128-byte program change table
//     part4-leds.typ              the 4 bytes of the front panel display
//     part4-examples.typ          complete frames of the common operations
//     part4-editor.typ            the Atari and Windows editors, the node values
//     assets/                     pictures used by the chapters
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/evolution-evs1/main.typ target/evolution-evs1-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *

#let book-theme = sys.inputs.at("book-theme", default: "amber")

#show: init.with(
  title: "Evolution EVS-1",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/evolution-evs1.yaml. The default keeps
  // a direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#af9e00"),
    cover-background: rgb("#af9e00").lighten(76%),
    heading-background: rgb("#af9e00").lighten(88%),
  ),
  copyright: copyright-notice(edition: "First draft, December 2026"),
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
#include "part1-frames.typ"
#include "part1-encodings.typ"
#include "part1-parameter.typ"
#include "part1-bulk.typ"
#include "part1-remote.typ"
#include "part2-layout.typ"
#include "part2-envelopes.typ"
#include "part2-lfos.typ"
#include "part2-modulation.typ"
#include "part2-nodes.typ"
#include "part2-algorithms.typ"
#include "part3-groups.typ"
#include "part3-utility.typ"
#include "part3-program-change.typ"
#include "part4-leds.typ"
#include "part4-examples.typ"
#include "part4-editor.typ"
