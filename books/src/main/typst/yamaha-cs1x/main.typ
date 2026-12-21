// =============================================================================
// Entry point of the book "Yamaha CS1x Sysex Format Reference".
//
//   yamaha-cs1x/
//     main.typ                            this file
//     lib.typ                             shared XG helpers
//     part1-overview.typ                  the instrument, the data model, the conventions
//     part1-history.typ                   Yamaha, the dance market and the CS line
//     part1-hardware.typ                  the AWM2 hardware, the mainboard, the controls
//     part1-midi-protocol.typ             the CS1x native frames, commands, universal messages
//     part1-encodings.typ                 the 7-bit constraint, nibbles, Detune, Master Tune
//     part1-modes.typ                     modes, bank select, selection domains
//     part2-addressing.typ                the Performance memory map
//     part2-system.typ                    the 24-byte CS1x System block
//     part2-common.typ                    the Performance Common structure
//     part2-effects.typ                   the Performance Effects structure
//     part2-controllers.typ               the Performance Controllers structure
//     part2-layers.typ                    the Performance Layer structure
//     part5-examples.typ                  complete messages
//     part5-cautions.typ                  the points that damage data or lose a transfer
//     part6-voice-catalogs.typ            the Performances, the Layer voices and the drum maps
//
// The XG part is shared with other Yamaha books in ../common/xg:
//     xg-core.typ                         the XG subset implemented by the CS1x
//     xg-v132.typ                         additions of XG Specifications V1.32 (not included here)
//     xg-v200.typ                         additions of XG Specifications v2.00 (not included here)
//
// The GS part is shared with other books in ../common/gs:
//     gs-core.typ                         the GS v1 (SC-55) subset implemented by the CS1x
//     gs-v1.typ                           the rest of the GS v1 baseline (not included here)
//     gs-sc88.typ                         SC-88 additions (not included here)
//     gs-sc88pro.typ                      SC-88Pro additions (not included here)
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-cs1x/main.typ target/yamaha-cs1x-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "../common/xg/xg-core.typ": xg-core
#import "../common/xg/profile-cs1x.typ": xg-profile-cs1x
#import "../common/gs/gs-core.typ": gs-core
#import "../common/gs/profile-cs1x.typ": gs-profile-cs1x
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "cobalt")

#show: init.with(
  title: "Yamaha CS1x",
  subtitle: "SysEx Format Reference",
  author: "2026",
  lang: "en",
  theme-name: book-theme,
  theme: (
    main: rgb("#1d7fc4"),
    cover-background: rgb("#1d7fc4").lighten(80%),
    heading-background: rgb("#1d7fc4").lighten(88%),
  ),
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
#include "part1-midi-protocol.typ"
#include "part1-encodings.typ"
#include "part1-modes.typ"
#include "part2-addressing.typ"
#include "part2-system.typ"
#include "part2-common.typ"
#include "part2-effects.typ"
#include "part2-controllers.typ"
#include "part2-layers.typ"

#part("XG")
#xg-core(xg-profile-cs1x)

#part("GS mode")
#gs-core(gs-profile-cs1x)

#part("Transfers and examples")
#include "part5-examples.typ"
#include "part5-cautions.typ"

#include "part6-voice-catalogs.typ"
