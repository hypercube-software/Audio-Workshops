// =============================================================================
// Entry point of the book "Novation MiniNova Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters, pictures) next to this file:
//
//   novation-mininova/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the instrument, the sources, the scope, the conventions
//     part1-history.typ           Novation, Chris Huggett and the Nova family
//     part1-hardware.typ          the synth engine, the STM32, the memory and the connectors
//     part1-frames.typ            the message, the commands, the firmware commands
//     part1-encodings.typ         the 7-bit bytes, the 32-bit checksum split, the update packing
//     part2-layout.typ            the 526-byte message, the 512-byte block, the header and the voice
//     part2-oscillators.typ       oscillators 1 to 3, the mixer and the noise source
//     part2-filter-envelopes.typ  filters, pan and the 6 envelopes
//     part2-lfos.typ              LFO 1 to 3 and their flags
//     part2-effects.typ           routing, slots, EQ, compressors, distortion, delay, reverb, chorus
//     part2-gator.typ             the Gator sequencer and its 32 levels
//     part2-vocoder.typ           vocoder, chorder and VocalTune
//     part2-arp.typ               arpeggiator and clock
//     part2-modulation.typ        the 20 modulation matrix slots
//     part2-tweaks.typ            the animate bits and the 8 tweak slots
//     part3-settings.typ          the 32-byte global settings block
//     part3-metadata-status.typ   patch metadata, device status and panel control
//     part3-checksums-banks.typ   per-patch checksum, bank checksum and bank operations
//     part4-remote.typ            the complete CC and NRPN tables
//     part4-enumerations.typ      waveforms, LFO shapes, sources, destinations and value tables
//     part4-examples.typ          complete messages for the common operations
//     part4-update.typ            the firmware update container and the version query
//     assets/                     pictures used by the chapters
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/novation-mininova/main.typ target/novation-mininova-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *

#let book-theme = sys.inputs.at("book-theme", default: "ocean")

#show: init.with(
  title: "Novation MiniNova",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/novation-mininova.yaml. The default
  // keeps a direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#1a7fa8"),
    cover-background: rgb("#1a7fa8").lighten(78%),
    heading-background: rgb("#1a7fa8").lighten(86%),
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
#include "part2-layout.typ"
#include "part2-oscillators.typ"
#include "part2-filter-envelopes.typ"
#include "part2-lfos.typ"
#include "part2-effects.typ"
#include "part2-gator.typ"
#include "part2-vocoder.typ"
#include "part2-arp.typ"
#include "part2-modulation.typ"
#include "part2-tweaks.typ"
#include "part3-settings.typ"
#include "part3-metadata-status.typ"
#include "part3-checksums-banks.typ"
#include "part4-remote.typ"
#include "part4-enumerations.typ"
#include "part4-examples.typ"
#include "part4-update.typ"
