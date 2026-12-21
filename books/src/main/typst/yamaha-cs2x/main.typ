// =============================================================================
// Entry point of the book "Yamaha CS2x Sysex Format Reference".
//
//   yamaha-cs2x/
//     main.typ                            this file
//     lib.typ                             shared XG helpers
//     part1-overview.typ                  the instrument, the data model, the conventions
//     part1-history.typ                   Yamaha Europe, the CS line and the CS2x
//     part1-hardware.typ                  the AWM2 hardware, the mainboard, the controls
//     part1-midi-protocol.typ             the CS2x native frames, commands, universal messages
//     part1-encodings.typ                 the 7-bit constraint, nibbles, Detune, Master Tune
//     part1-modes.typ                     modes, bank select, selection domains
//     part2-addressing.typ                the Performance memory map
//     part2-system.typ                    the 26-byte CS2x System block
//     part2-common.typ                    the Performance Common structure
//     part2-effects.typ                   the Performance Common FX structure
//     part2-controllers.typ               the Performance Common CC structure
//     part2-layers.typ                    the Performance Layer structure
//     part3-xg-extensions.typ             the CS2x XG Multi Part and Drum Setup extensions
//     part5-examples.typ                  complete messages
//     part5-cautions.typ                  the points that damage data or lose a transfer
//     part6-voice-catalogs.typ            the Performances, the voices and the drum maps
//
// The XG part is shared with other Yamaha books in ../common/xg:
//     xg-core.typ                         the XG core chapters
//     profile-cs2x.typ                    the XG data specific to the CS2x
//
// The GS part is shared with other books in ../common/gs:
//     gs-core.typ                         the GS v1 (SC-55) subset implemented by the CS2x
//     profile-cs2x.typ                    the GS data specific to the CS2x
//
// Compile from the books directory:
//   typst compile --no-pdf-tags --root src/main/typst src/main/typst/yamaha-cs2x/main.typ target/yamaha-cs2x-sysex-guide.pdf
// =============================================================================
#import "../common/settings.typ": *
#import "../common/xg/xg-core.typ": xg-core
#import "../common/xg/profile-cs2x.typ": xg-profile-cs2x
#import "../common/gs/gs-core.typ": gs-core
#import "../common/gs/profile-cs2x.typ": gs-profile-cs2x
#import "@preview/codly:1.3.0": codly

#let book-theme = sys.inputs.at("book-theme", default: "steel")

#show: init.with(
  title: "Yamaha CS2x",
  subtitle: "SysEx Format Reference",
  author: "2026",
  lang: "en",
  theme-name: book-theme,
  theme: (
    main: rgb("#2f7fb5"),
    cover-background: rgb("#2f7fb5").lighten(80%),
    heading-background: rgb("#2f7fb5").lighten(88%),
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
#xg-core(xg-profile-cs2x)
#include "part3-xg-extensions.typ"

#part("GS mode")
#gs-core(gs-profile-cs2x)

#part("Transfers and examples")
#include "part5-examples.typ"
#include "part5-cautions.typ"

#include "part6-voice-catalogs.typ"
