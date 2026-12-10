// =============================================================================
// Entry point of the book "Novation Summit Sysex Format Reference".
//
// Same structure as the other books: shared code in ../common, everything which
// is specific to this book (chapters, pictures) next to this file:
//
//   novation-summit/
//     main.typ                    this file
//     lib.typ                     helpers of the chapters
//     part1-overview.typ          the instrument, the missing documentation, the sources
//     part1-history.typ           Chris Huggett, the Wasp, the OSCar, the Peak and the Summit
//     part1-hardware.typ          the FPGA oscillators, the Cortex-M, the analog filters
//     part1-frames.typ            the message, the commands, the requests, the bank dumps
//     part1-encodings.typ         the 8-bit and 14-bit encodings, the waveform samples
//     part2-layout.typ            the 510-byte Single patch: name, voice, oscillator common
//     part2-oscillators.typ       oscillators 1 to 3 and the mixer
//     part2-filter-envelopes.typ  filter, voice pan and spread, the 3 envelopes
//     part2-lfos.typ              LFO 1 to 4
//     part2-effects.typ           distortion, delay, reverb, chorus
//     part2-arp.typ               clock and arpeggiator
//     part2-animate.typ           animate holds and envelope times
//     part2-modulation.typ        the modulation matrices
//     part2-patch-params.typ      tuning table, dual filter, audio input, FM oscillators
//     part3-multi.typ             the 1022-byte Multi patch: Part A, Part B, the mode fields
//     part3-settings.typ          the 512-byte block of global settings
//     part4-remote.typ            the CC and NRPN parameters
//     part4-wavetables.typ        the built-in wavetables and the user waveforms
//     part4-tuning-firmware.typ   MIDI Tuning Standard and the firmware update container
//     part4-enumerations.typ      the value tables used by the patch and the controllers
//     part4-examples.typ          complete messages for the common operations
//     assets/                     pictures used by the chapters (create it if needed)
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/novation-summit/main.typ target/novation-summit-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *

#let book-theme = sys.inputs.at("book-theme", default: "azure")

#show: init.with(
  title: "Novation Summit",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  // Theme selected by config/books/novation-summit.yaml. The default
  // keeps a direct `typst compile` working without --input.
  theme-name: book-theme,
  // Colours of this book. Any key not set here falls back to `default-theme`.
  theme: (
    main: rgb("#1a4b7f"),
    cover-background: rgb("#1a4b7f").lighten(76%),
    heading-background: rgb("#1a4b7f").lighten(84%),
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
#include "part1-frames.typ"
#include "part1-encodings.typ"
#include "part2-layout.typ"
#include "part2-oscillators.typ"
#include "part2-filter-envelopes.typ"
#include "part2-lfos.typ"
#include "part2-effects.typ"
#include "part2-arp.typ"
#include "part2-animate.typ"
#include "part2-modulation.typ"
#include "part2-patch-params.typ"
#include "part3-multi.typ"
#include "part3-settings.typ"
#include "part4-remote.typ"
#include "part4-wavetables.typ"
#include "part4-tuning-firmware.typ"
#include "part4-enumerations.typ"
#include "part4-examples.typ"
