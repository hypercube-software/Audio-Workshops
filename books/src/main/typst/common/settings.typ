// =============================================================================
// Shared settings for every book of the Audio-Workshops documentation.
//
// The Typst project root is books/src/main/typst. Each book lives in its own
// sub-directory and only keeps what is specific to it:
//
//   books/src/main/typst/
//     common/                 this file, the template and the shared artwork
//     kurzweil/               book "Inside V.A.S.T data model", entry point main.typ
//     roland-se-02/           book "Roland SE-02 Sysex format", entry point main.typ
//     akai-mpk261/            book "AKAI MPK-261 Sysex and Memory Reference", entry point main.typ
//     boss-ds-330/            book "Boss DS-330 Sysex format", entry point main.typ
//     novation-summit/        book "Novation Summit Sysex Format Reference", entry point main.typ
//     evolution-evs1/         book "Evolution EVS-1 Sysex Format Reference", entry point main.typ
//     emu-morpheus/           book "E-mu Morpheus & UltraProteus Sysex Format Reference", entry point main.typ
//     ensoniq-vfx/            book "Ensoniq VFX Sysex Format Reference", entry point main.typ
//     m-audio-venom/          book "M-Audio Venom Sysex Format Reference", entry point main.typ
//     yamaha-tx81z/           book "Yamaha TX-81z Sysex Format Reference", entry point main.typ
//     yamaha-tg500/           book "Yamaha TG-500 Sysex Format Reference", entry point main.typ
//     yamaha-tg33/            book "Yamaha TG-33 Sysex Format Reference", entry point main.typ
//     yamaha-tq5/             book "Yamaha TQ-5 Sysex Format Reference", entry point main.typ
//     yamaha-cs1x/            book "Yamaha CS1x Sysex Format Reference", entry point main.typ
//     yamaha-cs2x/            book "Yamaha CS2x Sysex Format Reference", entry point main.typ
//
// A book entry point reuses this file and only overrides what differs. The
// theme id comes from config/books/<book>.yaml; CompileTypstBooks passes
// it with --input, and the same id is the default for a direct compilation:
//
//   #import "../common/settings.typ": *
//
//   #let book-theme = sys.inputs.at("book-theme", default: "blue")
//
//   #show: init.with(
//     title: "My book",
//     theme-name: book-theme,
//     theme: (
//       main: rgb("#19a3f3"),                // accent colour
//       cover-background: rgb("#e1f5fe"),    // title band of the cover page
//       heading-background: rgb("#e1f5fe"),  // title band of the chapters
//       header-background: rgb("#f5f5f5"),   // running page header
//     ),
//   )
//   #include "part1.typ"
//
// Always compile with an explicit root, otherwise Typst refuses to read the
// files of "common" (it never reads outside of the project root):
//
//   typst compile --root books/src/main/typst \
//     books/src/main/typst/kurzweil/main.typ kurzweil-sysex-guide.pdf
// =============================================================================
#import "@preview/bytefield:0.0.8": *
#import "@preview/codly:1.3.0": *
#import "@preview/codly-languages:0.1.1": *
#import "@preview/rivet:0.3.1": *

#import "template/lib.typ": (
  appendices, book, chapter, chapter-banners, corollary, definition, example, exercise, index, make-index, my-bibliography, notation,
  part, part-background-state, part-change, problem, proposition, remark, scr, theorem, update-heading-image, vocabulary,
)

// -----------------------------------------------------------------------------
// Artwork shared by the books, in fifteen colour variants. Files are produced by
// books/src/main/generator/GenerateSvgBackgrounds.java during the initialize phase of
// books/pom.xml, and sized to the real print area: A4 for the cover, 21 x 9.4 cm
// for the banners. config/themes.yaml gives each variant its seed and its
// colours; config/books/<book>.yaml names the variant the book uses.
//
// Those paths are resolved relative to THIS file, so a book can reuse them whatever
// its own sub-directory is. A book which needs its own picture simply passes another
// `image(..)` to `init` (cover:) or to `chapter` (image:).
#let blue-book-cover = image("assets/generated/blue/cover.svg")
#let blue-part-background = image("assets/generated/blue/part.svg")
#let blue-chapter-banner = image("assets/generated/blue/banner-hexagon.svg")
#let blue-outline-banner = image("assets/generated/blue/banner-wave.svg")
#let blue-bands-banner = image("assets/generated/blue/banner-bands.svg")

#let red-book-cover = image("assets/generated/red/cover.svg")
#let red-part-background = image("assets/generated/red/part.svg")
#let red-chapter-banner = image("assets/generated/red/banner-hexagon.svg")
#let red-outline-banner = image("assets/generated/red/banner-wave.svg")
#let red-bands-banner = image("assets/generated/red/banner-bands.svg")

#let green-book-cover = image("assets/generated/green/cover.svg")
#let green-part-background = image("assets/generated/green/part.svg")
#let green-chapter-banner = image("assets/generated/green/banner-hexagon.svg")
#let green-outline-banner = image("assets/generated/green/banner-wave.svg")
#let green-bands-banner = image("assets/generated/green/banner-bands.svg")

#let purple-book-cover = image("assets/generated/purple/cover.svg")
#let purple-part-background = image("assets/generated/purple/part.svg")
#let purple-chapter-banner = image("assets/generated/purple/banner-hexagon.svg")
#let purple-outline-banner = image("assets/generated/purple/banner-wave.svg")
#let purple-bands-banner = image("assets/generated/purple/banner-bands.svg")

#let azure-book-cover = image("assets/generated/azure/cover.svg")
#let azure-part-background = image("assets/generated/azure/part.svg")
#let azure-chapter-banner = image("assets/generated/azure/banner-hexagon.svg")
#let azure-outline-banner = image("assets/generated/azure/banner-wave.svg")
#let azure-bands-banner = image("assets/generated/azure/banner-bands.svg")

#let amber-book-cover = image("assets/generated/amber/cover.svg")
#let amber-part-background = image("assets/generated/amber/part.svg")
#let amber-chapter-banner = image("assets/generated/amber/banner-hexagon.svg")
#let amber-outline-banner = image("assets/generated/amber/banner-wave.svg")
#let amber-bands-banner = image("assets/generated/amber/banner-bands.svg")

#let indigo-book-cover = image("assets/generated/indigo/cover.svg")
#let indigo-part-background = image("assets/generated/indigo/part.svg")
#let indigo-chapter-banner = image("assets/generated/indigo/banner-hexagon.svg")
#let indigo-outline-banner = image("assets/generated/indigo/banner-wave.svg")
#let indigo-bands-banner = image("assets/generated/indigo/banner-bands.svg")

#let teal-book-cover = image("assets/generated/teal/cover.svg")
#let teal-part-background = image("assets/generated/teal/part.svg")
#let teal-chapter-banner = image("assets/generated/teal/banner-hexagon.svg")
#let teal-outline-banner = image("assets/generated/teal/banner-wave.svg")
#let teal-bands-banner = image("assets/generated/teal/banner-bands.svg")

#let orange-book-cover = image("assets/generated/orange/cover.svg")
#let orange-part-background = image("assets/generated/orange/part.svg")
#let orange-chapter-banner = image("assets/generated/orange/banner-hexagon.svg")
#let orange-outline-banner = image("assets/generated/orange/banner-wave.svg")
#let orange-bands-banner = image("assets/generated/orange/banner-bands.svg")

#let crimson-book-cover = image("assets/generated/crimson/cover.svg")
#let crimson-part-background = image("assets/generated/crimson/part.svg")
#let crimson-chapter-banner = image("assets/generated/crimson/banner-hexagon.svg")
#let crimson-outline-banner = image("assets/generated/crimson/banner-wave.svg")
#let crimson-bands-banner = image("assets/generated/crimson/banner-bands.svg")

#let slate-book-cover = image("assets/generated/slate/cover.svg")
#let slate-part-background = image("assets/generated/slate/part.svg")
#let slate-chapter-banner = image("assets/generated/slate/banner-hexagon.svg")
#let slate-outline-banner = image("assets/generated/slate/banner-wave.svg")
#let slate-bands-banner = image("assets/generated/slate/banner-bands.svg")

#let violet-book-cover = image("assets/generated/violet/cover.svg")
#let violet-part-background = image("assets/generated/violet/part.svg")
#let violet-chapter-banner = image("assets/generated/violet/banner-hexagon.svg")
#let violet-outline-banner = image("assets/generated/violet/banner-wave.svg")
#let violet-bands-banner = image("assets/generated/violet/banner-bands.svg")

#let magenta-book-cover = image("assets/generated/magenta/cover.svg")
#let magenta-part-background = image("assets/generated/magenta/part.svg")
#let magenta-chapter-banner = image("assets/generated/magenta/banner-hexagon.svg")
#let magenta-outline-banner = image("assets/generated/magenta/banner-wave.svg")
#let magenta-bands-banner = image("assets/generated/magenta/banner-bands.svg")

#let cobalt-book-cover = image("assets/generated/cobalt/cover.svg")
#let cobalt-part-background = image("assets/generated/cobalt/part.svg")
#let cobalt-chapter-banner = image("assets/generated/cobalt/banner-hexagon.svg")
#let cobalt-outline-banner = image("assets/generated/cobalt/banner-wave.svg")
#let cobalt-bands-banner = image("assets/generated/cobalt/banner-bands.svg")

#let steel-book-cover = image("assets/generated/steel/cover.svg")
#let steel-part-background = image("assets/generated/steel/part.svg")
#let steel-chapter-banner = image("assets/generated/steel/banner-hexagon.svg")
#let steel-outline-banner = image("assets/generated/steel/banner-wave.svg")
#let steel-bands-banner = image("assets/generated/steel/banner-bands.svg")

// Backward-compatible names used by the Kurzweil book.
#let book-cover = blue-book-cover
#let chapter-banner = blue-chapter-banner
#let outline-banner = blue-outline-banner
#let bands-banner = blue-bands-banner

// Artwork of one theme. CompileTypstBooks passes the theme of
// config/books/<book>.yaml with `--input book-theme=<id>`; each main.typ
// gives the same id as a default, so a direct `typst compile` keeps working
// without the input.
#let theme-artwork(theme) = (
  cover: image("assets/generated/" + theme + "/cover.svg"),
  part-background: image("assets/generated/" + theme + "/part.svg"),
  banners: (
    image("assets/generated/" + theme + "/banner-hexagon.svg"),
    image("assets/generated/" + theme + "/banner-wave.svg"),
    image("assets/generated/" + theme + "/banner-bands.svg"),
  ),
  image-index: image("assets/generated/" + theme + "/banner-wave.svg"),
)

// Chapter banners cycled by `chapter` when no `image:` is given, one set per colour.
#let blue-banners = (blue-chapter-banner, blue-outline-banner, blue-bands-banner)
#let red-banners = (red-chapter-banner, red-outline-banner, red-bands-banner)
#let green-banners = (green-chapter-banner, green-outline-banner, green-bands-banner)
#let purple-banners = (purple-chapter-banner, purple-outline-banner, purple-bands-banner)
#let azure-banners = (azure-chapter-banner, azure-outline-banner, azure-bands-banner)
#let amber-banners = (amber-chapter-banner, amber-outline-banner, amber-bands-banner)
#let indigo-banners = (indigo-chapter-banner, indigo-outline-banner, indigo-bands-banner)
#let teal-banners = (teal-chapter-banner, teal-outline-banner, teal-bands-banner)
#let orange-banners = (orange-chapter-banner, orange-outline-banner, orange-bands-banner)
#let crimson-banners = (crimson-chapter-banner, crimson-outline-banner, crimson-bands-banner)
#let slate-banners = (slate-chapter-banner, slate-outline-banner, slate-bands-banner)
#let violet-banners = (violet-chapter-banner, violet-outline-banner, violet-bands-banner)
#let magenta-banners = (magenta-chapter-banner, magenta-outline-banner, magenta-bands-banner)
#let cobalt-banners = (cobalt-chapter-banner, cobalt-outline-banner, cobalt-bands-banner)
#let steel-banners = (steel-chapter-banner, steel-outline-banner, steel-bands-banner)

// -----------------------------------------------------------------------------
// Default colours, overridable per book with `init.with(theme: (..))`.
// A book only overrides the keys it cares about, the others keep the values
// below because the given dictionary is merged on top of this one.
//
//   main                accent colour (links, heading numbers, part pages...)
//   cover-background    background of the title band of the cover page,
//                       `auto` derives it from `main` (lighten 70%)
//   heading-background  background of the chapter title band
//   header-background   background of the running page header,
//                       `none` keeps the header transparent
// -----------------------------------------------------------------------------
#let default-theme = (
  main: rgb("#19a3f3"),
  cover-background: auto,
  heading-background: rgb("#FFFFFFAA"),
  header-background: none,
)

// Standard copyright block shared by the books.
// `edition` is the optional printing note at the end of the block (none = hidden).
#let copyright-notice(edition: none) = [
  #link("https://github.com/hypercube-software", "HYPERCUBE-SOFTWARE")

  This work is licensed under the Creative Commons
  Attribution-NonCommercial-ShareAlike 4.0 International License (CC BY-NC-SA 4.0).
  You may share and adapt it, provided you give appropriate credit, do not use it for
  commercial purposes and distribute your contributions under the same license.
  To view a copy of this license, visit
  #link("https://creativecommons.org/licenses/by-nc-sa/4.0/").

  #if edition != none { emph(edition) }
]

// Light colours for bytefield cells. One shade per hue.
#let l_gray = gray.lighten(55%)
#let l_blue = blue.lighten(55%)
#let l_orange = orange.lighten(55%)
#let l_green = green.lighten(55%)
#let l_purple = purple.lighten(55%)
#let l_red = red.lighten(55%)
#let l_yellow = yellow.lighten(55%)

// The standard figure of "The encoding of the data": the value on 1 row, its
// MIDI bytes under it, the fixed bits of each byte in grey "fixed 0", the data
// bits in alternating colours, and the legend.
//
// `value-bits`: the bits of the value, most significant first ("01001000110100").
// `groups`: the data bits carried by each MIDI byte, for example (7, 7) for a
// 14-bit value in 2 bytes, or (4, 4) for a byte in 2 nibbles.
#let encoding-figure(
  value-bits,
  groups,
  caption: [],
  value-label: [*Value*],
  wire-label: [*MIDI*],
  fills: (l_blue, l_purple),
) = {
  let total = groups.fold(0, (a, b) => a + b)
  assert.eq(
    value-bits.len(),
    total,
    message: "encoding-figure: the bit string does not match the groups",
  )
  let digits = value-bits.clusters()
  let fill-of(g) = fills.at(calc.rem(g, fills.len()))
  let value-cells = ()
  let wire-cells = ()
  let idx = 0
  for (g, k) in groups.enumerate() {
    for _ in range(k) {
      value-cells.push(bits(1, fill: fill-of(g))[#digits.at(idx)])
      idx += 1
    }
  }
  idx = 0
  for (g, k) in groups.enumerate() {
    for _ in range(8 - k) {
      wire-cells.push(bits(1, fill: l_gray)[0])
    }
    for _ in range(k) {
      wire-cells.push(bits(1, fill: fill-of(g))[#digits.at(idx)])
      idx += 1
    }
  }
  let legend-items = ()
  let hi = total - 1
  for (g, k) in groups.enumerate() {
    let lo = hi - k + 1
    legend-items.push((fill-of(g), [bits #hi to #lo]))
    hi = lo - 1
  }
  legend-items.push((l_gray, [fixed 0]))
  figure(
    block[
      #set text(size: 8.5pt)
      #grid(
        columns: (auto, auto),
        column-gutter: 1em,
        row-gutter: 0.5em,
        align: (right + horizon, left + horizon),
        value-label,
        bytefield(bpr: total, ..value-cells),
        wire-label,
        bytefield(bpr: 8 * groups.len(), ..wire-cells),
      )
      #block(
        width: 100%,
        above: 5pt,
        text(size: 8pt, {
          for (i, (fill, name)) in legend-items.enumerate() {
            if i > 0 [ · ]
            box(fill: fill, width: 7pt, height: 7pt, radius: 1pt)
            [ #name ]
          }
        }),
      )
    ],
    caption: caption,
  )
}

// A 1 or 2 character bytefield label turned -90 degrees, for a cell narrower than
// the text. The reflow makes the rotated text the size of its bounding box.
#let vlabel(body) = rotate(-90deg, reflow: true, body)

// Code block without line numbers: #nonum[` ... `]. Resets the codly number format afterwards.
#let nonum(body) = {
  codly(number-format: none)
  body
  codly(number-format: numbering.with("1"))
}

// Block that keeps the next paragraph indented (Typst only indents paragraphs that follow a paragraph).
#let kblock(body) = {
  block(breakable: false, above: 1.2em, below: 1.2em, body)
  box(width: 0pt)
}

// -----------------------------------------------------------------------------
// Document entry point of a book: `#show: init.with(title: ..)`.
// Everything which is not listed here keeps the defaults of `template/book`,
// the only mandatory argument is the document itself, given by the show rule.
// -----------------------------------------------------------------------------
#let init(
  doc,
  title: "Untitled",
  subtitle: "",
  author: (),
  date: datetime.today,
  lang: "en",
  theme: (:),
  theme-name: none,
  cover: book-cover,
  image-index: outline-banner,
  banners: (),
  part-background: none,
  copyright: none,
  list-of-figure-title: "List of Figures",
  list-of-table-title: "List of Tables",
  figure-numbering: "1",
  supplement-chapter: "Chapter",
  supplement-part: "Part",
  part-style: 0,
  outline-depth: 4,
) = {
  // Book specific colours on top of the shared defaults
  let palette = default-theme + theme

  // When the build names a theme, it supplies the artwork: the book
  // configuration remains the single source of truth for its colour variant.
  let art = if theme-name == none { (:) } else { theme-artwork(theme-name) }
  let actual-cover = art.at("cover", default: cover)
  let actual-image-index = art.at("image-index", default: image-index)
  let actual-banners = art.at("banners", default: banners)
  let actual-part-background = art.at("part-background", default: part-background)

  // Banners cycled by `chapter`: the chapter number picks one from the theme,
  // so a book only names its theme with `theme-name`.
  chapter-banners.update(x => actual-banners)
  part-background-state.update(x => actual-part-background)

  show: codly-init.with()
  codly(
    enabled: true,
    fill: luma(230),
    zebra-fill: none,
    stroke: 1pt + luma(200),
  )

  show: book.with(
    title: title,
    subtitle: subtitle,
    date: date,
    author: author,
    main-color: palette.main,
    cover-background: palette.cover-background,
    heading-background: palette.heading-background,
    header-background: palette.header-background,
    lang: lang,
    cover: actual-cover,
    image-index: actual-image-index,
    list-of-figure-title: list-of-figure-title,
    list-of-table-title: list-of-table-title,
    figure-numbering: figure-numbering,
    supplement-chapter: supplement-chapter,
    supplement-part: supplement-part,
    part-style: part-style,
    outline-depth: outline-depth,
    copyright: copyright,
    lowercase-references: false,
  )

  // Force footer init after template init
  set page(
    footer: context {
      if here().page() > 1 {
        // Pour éviter le numéro sur la page de garde
        // Part pages paint a dark background: their page number goes white.
        let on-part = part-change.at(here()) and part-background-state.at(here()) != none
        align(center, text(fill: if on-part { white } else { black }, counter(page).display()))
      }
    },
  )

  // Custom thmbox
  let solution(name: none, body) = {
    context {
      thmbox(
        "solution",
        "Solution",
        stroke: (left: 4pt + green),
        radius: 0em,
        inset: 0.65em,
        namefmt: x => [*--- #x.*],
        separator: h(0.2em),
        titlefmt: x => text(fill: green, weight: "bold", x),
        fill: green.lighten(90%),
        base_level: 1,
      )(name: name, body)
    }
  }

  doc
}

#let binary_block(title, size, fill_color) = {
  rect(
    width: 100%,
    height: 40pt,
    fill: fill_color,
    stroke: 1pt + black,
    align(center + horizon)[*#title* \ #size],
  )
}
#let binary_spacer(title, fill_color) = {
  rect(
    width: 100%,
    height: 70pt,
    fill: fill_color,
    stroke: 1pt + black,
    align(center + horizon)[*#title*],
  )
}
