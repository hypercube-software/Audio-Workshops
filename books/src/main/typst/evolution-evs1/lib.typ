// =============================================================================
// Helpers shared by the chapters of the EVS-1 book.
//
// The tables of this book follow the layout of the other books: a plain
// `table` with a grey header row, wrapped in a `figure` so that it gets a
// number, a caption and an entry in the list of tables.
//
// The parameter tables are dense, so they are set in a smaller font: `ptable`
// is a `table` whose body is set at 8.5pt (captions keep the size of the book).
// =============================================================================
#import "../common/settings.typ": *

// A light grey for the optional part of a frame, distinct from the grey of the
// fixed header.
#let l_payload = gray.lighten(72%)

// A parameter table. Same arguments as `table`.
#let ptable(..args) = {
  let named = args.named()
  let fill = named.at("fill", default: (x, y) => if y == 0 { luma(230) })
  let rest = named.pairs().filter(p => p.first() != "fill").to-dict()
  text(size: 8.5pt, table(
    align: left,
    fill: fill,
    stroke: 0.5pt,
    ..rest,
    ..args.pos(),
  ))
}

// Header row of a `ptable`.
#let head(..cells) = table.header(..cells)

// Figures are breakable by default, which is what lets a long table run over
// several pages. `kfigure` is for the small tables whose caption must stay
// with the table: the block around the figure is not breakable, so both go to
// the next page together.
#let kfigure(..args) = align(center, block(breakable: false, figure(..args)))

// A reference to a chapter of *another part*.
//
// Chapter numbers restart in every part, so a plain `@chap-...` prints "Chapter
// 2" and says nothing about which part it is in. This helper prints the part
// and the chapter, and stays clickable in the PDF.
#let cref(target) = context {
  let first-of(v) = if type(v) == array { v.first() } else { v }
  let chap = first-of(counter(heading).at(target))
  let pt = first-of(counter("part-counter").at(target))
  link(target, [Part #numbering("I", pt), chapter #chap])
}

// Legend of the coloured fields, set under the bytefield of a frame figure.
//
// Each argument is a pair: a fill colour and the name of the field.
//   #frame-legend((l_blue, [type]), (l_green, [argument]))
#let frame-legend(..fields) = block(
  width: 100%,
  above: 5pt,
  text(
    size: 8pt,
    for (i, (fill, name)) in fields.pos().enumerate() {
      if i > 0 [ · ]
      box(fill: fill, width: 7pt, height: 7pt, radius: 1pt)
      [ #name ]
    },
  ),
)

// A bytefield with its legend, ready for a `figure`.
#let frame(figure, ..fields) = [
  #figure
  #frame-legend(..fields)
]

// Callout used for a point whose semantic is only partly established, or for a
// behaviour that would damage the sound memory.
#let caveat(body) = block(
  width: 100%,
  inset: 8pt,
  radius: 3pt,
  fill: luma(245),
  stroke: (left: 2.5pt + rgb("#af9e00")),
  body,
)

// A sub-heading of an algorithm section: a numbered level 3 heading, kept out
// of the outline so the table of contents stays readable.
#let algosub(title) = heading(level: 3, outlined: false, title)

// A C transcription of 1 algorithm, set in a smaller font with no line
// numbers: the instructions are already numbered by the listing itself.
#let cblock(body) = text(size: 7.2pt, nonum(body))

// A hexadecimal byte as it travels in a MIDI frame.
#let byte(v) = raw(v)

// A parameter offset, the `oo` byte of a Parameter Change.
#let off(v) = raw(v)
