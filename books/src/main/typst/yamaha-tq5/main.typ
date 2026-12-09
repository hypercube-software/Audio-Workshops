// =============================================================================
// Entry point of the book "Yamaha TQ-5 Sysex Format Reference".
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "magenta")

#show: init.with(
  title: "Yamaha TQ-5",
  subtitle: "Sysex Format Reference",
  author: "2026",
  lang: "en",
  theme-name: book-theme,
  copyright: copyright-notice(edition: "First draft, December 2026"),
  list-of-figure-title: "List of Figures",
  list-of-table-title: "List of Tables",
  supplement-chapter: "Chapter",
  supplement-part: "Part",
  part-style: 0,
  outline-depth: 4,
)

#codly(display-name: false)

#include "part1-overview.typ"
#include "part1-history.typ"
#include "part1-hardware.typ"
#include "part1-frames.typ"
#include "part1-addressing.typ"
#include "part2-vced.typ"
#include "part2-vmem.typ"
#include "part2-additional.typ"
#include "part3-system.typ"
#include "part3-effects.typ"
#include "part3-sequencer.typ"
#include "part4-transfers.typ"
#include "part4-examples.typ"
#include "part4-cautions.typ"
