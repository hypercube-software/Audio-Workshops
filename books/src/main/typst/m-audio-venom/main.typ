// =============================================================================
// Entry point of the book "M-Audio Venom Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters, pictures) next to this file:
//
//   m-audio-venom/
//     main.typ                       this file
//     lib.typ                        helpers of the chapters
//     part1-overview.typ             the instrument, the data model, the conventions
//     part1-hardware.typ             the rear panel, the 2 USB MIDI ports, the DSP
//     part1-history.typ              the design history of the instrument
//     part1-frames.typ               the message format, the commands, the identity
//     part1-encodings.typ            the 8-to-7 packing, the checksum, the 14-bit values
//     part1-addressing.typ           the 3 address bytes, the edit buffers, the banks
//     part2-single.typ               the 199-byte Single patch block
//     part2-envelopes-oscillators.typ  the 3 envelopes, the oscillators, the pre-mixer
//     part2-lfos-modulation.typ      the 3 LFOs and the 16 modulation routes
//     part2-filter-voice.typ         the filter, the glide, the transposition, the channel strip
//     part2-tone-dynamics.typ        the EQ, the tremolo, the insert effects, the decimator
//     part2-reverb-master.typ        the reverb, the delay, the mixer and the master EQ
//     part3-multi.typ                the 173-byte Multi block
//     part3-multi-parts.typ          the 4 parts and their Single blocks
//     part3-global.typ               the 20-byte block of global settings
//     part4-arp-header.typ           the 20-byte Arp header
//     part4-arp-pattern.typ          the 1024-byte Arp pattern
//     part4-transfers.typ            the ACK, NAK and Cancel handshake
//     part4-examples.typ             complete messages for the common operations
//     part4-cautions.typ             the points that damage data or lose a transfer
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/m-audio-venom/main.typ target/m-audio-venom-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "orange")

#show: init.with(
  title: "M-Audio Venom",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/m-audio-venom.yaml. The default keeps a
  // direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#d97a24"),
    cover-background: rgb("#d97a24").lighten(80%),
    heading-background: rgb("#d97a24").lighten(88%),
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
#include "part1-addressing.typ"
#include "part2-single.typ"
#include "part2-envelopes-oscillators.typ"
#include "part2-lfos-modulation.typ"
#include "part2-filter-voice.typ"
#include "part2-tone-dynamics.typ"
#include "part2-reverb-master.typ"
#include "part3-multi.typ"
#include "part3-multi-parts.typ"
#include "part3-global.typ"
#include "part4-arp-header.typ"
#include "part4-arp-pattern.typ"
#include "part4-transfers.typ"
#include "part4-examples.typ"
#include "part4-cautions.typ"
